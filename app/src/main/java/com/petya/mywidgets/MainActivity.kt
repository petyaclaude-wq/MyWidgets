package com.petya.mywidgets

import android.Manifest
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.res.ColorStateList
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.RippleDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import java.util.Calendar
import java.util.concurrent.Executors
import kotlin.math.max

@Suppress("DEPRECATION", "MissingPermission")
class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var cityBtn: Button
    private lateinit var listBox: LinearLayout
    private lateinit var gridBox: LinearLayout
    private lateinit var bannerText: TextView
    private lateinit var bannerCancel: Button
    private lateinit var myScroll: ScrollView
    private lateinit var libScroll: ScrollView
    private lateinit var rootView: FrameLayout
    private lateinit var backdrop: BackdropView
    private lateinit var panel: LinearLayout
    private lateinit var glassRow: LinearLayout
    private lateinit var glassSwitch: Switch
    private lateinit var glassSeek: SeekBar
    private lateinit var glassLabel: TextView
    private lateinit var ghostTransparencySeek: SeekBar
    private val tabBtns = mutableListOf<Button>()
    private val chipBtns = mutableListOf<Button>()
    private val previewExecutor = Executors.newSingleThreadExecutor()
    private val backupExecutor = Executors.newSingleThreadExecutor()
    private var backupProgressDialog: AlertDialog? = null
    @Volatile private var previewGeneration = 0
    @Volatile private var locationRequestGeneration = 0
    private var locationCancellationSignal: CancellationSignal? = null
    private var pendingLocationManager: LocationManager? = null
    private var pendingLocationListener: LocationListener? = null
    private var pendingBgId = 0
    private var libType = 0
    private var libTarget = 0
    private var currentTab = 0

    private val REQUEST_BACKUP_EXPORT = 4101
    private val REQUEST_BACKUP_IMPORT = 4102
    private val RESTORE_TRANSACTION_KEY = "__internal_restore_transaction"
    private val MAX_BACKUP_ENTRIES = 512
    private val MAX_BACKUP_TOTAL_BYTES = 100L * 1024L * 1024L
    private val MAX_BACKUP_ASSET_BYTES = 15L * 1024L * 1024L
    private val MAX_BACKUP_PREFS_BYTES = 8L * 1024L * 1024L
    private val MAX_BACKUP_MANIFEST_BYTES = 1024L * 1024L
    private var pendingUpdateInstallFile: File? = null

    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    // Цвет кнопок и цвет обоев хранятся отдельно. Режим связи:
    // -1 — цвет обоев задаёт оба цвета; 0 — цвета независимы;
    // 1 — цвет кнопок задаёт оба цвета.
    private val DEF_UI = 0xFFFACC15.toInt()
    private val DEF_WALLPAPER = 0xFFFEFCE8.toInt()
    private val COLOR_MODE_WALLPAPER = -1
    private val COLOR_MODE_SEPARATE = 0
    private val COLOR_MODE_BUTTONS = 1
    private var uiColor = 0xFFFACC15.toInt()
    private var wallpaperColor = DEF_WALLPAPER
    private var colorMode = COLOR_MODE_SEPARATE
    private var appWallpaperBitmap: Bitmap? = null
    private var wallpaperStyle = BackdropView.STYLE_SAMPLE
    private val wallpaperStylePreviews = mutableListOf<BackdropPreviewView>()
    private val colorModeButtons = mutableListOf<Button>()
    private var wallpaperPickerView: ColorPickerView? = null
    private var buttonPickerView: ColorPickerView? = null
    private var wallpaperResetButton: Button? = null
    private var buttonResetButton: Button? = null
    private var glassOn = false
    private var glassPct = 50
    private var glassTransparency = 68
    private var ghostTransparency = 100
    private var glassBlur = 12
    private var glassHighlights = true
    private var glassReflections = true
    private var glassEdge = true
    private var BG = 0xFFFEFCE8.toInt()
    private var INK = 0xFF1F2937.toInt()
    private var SUB = 0xFF6B7280.toInt()
    private var TONE = 0xFFFEF08A.toInt()
    private var TONE2 = 0xFFFDE68A.toInt()

    private fun loadTheme() {
        uiColor = Store.num(this, "ui_color", DEF_UI)
        val legacyHsv = FloatArray(3)
        Color.colorToHSV(uiColor, legacyHsv)
        val legacyWallpaper = Color.HSVToColor(
            floatArrayOf(legacyHsv[0], legacyHsv[1] * 0.08f, legacyHsv[2])
        )
        wallpaperColor = Store.num(this, "ui_wallpaper_color", legacyWallpaper)
        wallpaperStyle = Store.num(this, "ui_wallpaper_style", BackdropView.STYLE_SAMPLE)
        colorMode = Store.num(this, "ui_color_mode", COLOR_MODE_SEPARATE)
            .coerceIn(COLOR_MODE_WALLPAPER, COLOR_MODE_BUTTONS)
        glassOn = Store.num(this, "ui_glass_on", 0) == 1
        glassPct = Store.num(this, "ui_glass", 50)
        glassTransparency = Store.num(this, "ui_glass_transparency", 68)
        ghostTransparency = Store.num(this, "ui_ghost_transparency", 82).coerceIn(0, 100)
        glassBlur = Store.num(this, "ui_glass_blur", 12)
        glassHighlights = Store.num(this, "ui_glass_highlights", 1) == 1
        glassReflections = Store.num(this, "ui_glass_reflections", 1) == 1
        glassEdge = Store.num(this, "ui_glass_edge", 1) == 1
        computeTheme()
    }

    private fun computeTheme() {
        val effectiveWallpaper = if (colorMode == COLOR_MODE_BUTTONS) uiColor else wallpaperColor
        val effectiveButtons = if (colorMode == COLOR_MODE_WALLPAPER) wallpaperColor else uiColor
        BG = effectiveWallpaper

        val hsv = FloatArray(3)
        Color.colorToHSV(effectiveButtons, hsv)
        val hue = hsv[0]
        val saturation = hsv[1]
        val brightness = hsv[2]

        // Кнопки используют выбранный оттенок напрямую: чистый чёрный
        // и остальные тёмные оттенки не осветляются скрытым минимумом.
        TONE = effectiveButtons
        val borderValue = if (brightness >= 0.5f) {
            (brightness * 0.78f).coerceAtLeast(0.35f)
        } else {
            (brightness * 1.25f).coerceAtMost(0.90f)
        }
        TONE2 = Color.HSVToColor(floatArrayOf(hue, saturation, borderValue))

        val luminance = (
            0.2126f * Color.red(BG) +
            0.7152f * Color.green(BG) +
            0.0722f * Color.blue(BG)
        ) / 255f
        val darkSurface = luminance < 0.48f
        INK = if (darkSurface) 0xFFF9FAFB.toInt() else 0xFF1F2937.toInt()
        SUB = if (darkSurface) 0xFFB8C2D1.toInt() else 0xFF6B7280.toInt()
    }

    private fun updateSystemBars() {
        window.statusBarColor = BG
        window.navigationBarColor = BG
        val luminance = (
            0.2126f * Color.red(BG) +
            0.7152f * Color.green(BG) +
            0.0722f * Color.blue(BG)
        ) / 255f
        window.decorView.systemUiVisibility = if (luminance >= 0.48f) {
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        } else {
            0
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        recoverInterruptedRestore()
        cleanupStaleUpdateApk()
        loadTheme()
        updateSystemBars()

        rootView = FrameLayout(this)
        backdrop = BackdropView(this)
        rootView.addView(backdrop, FrameLayout.LayoutParams(MATCH, MATCH))

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val content = FrameLayout(this)
        myScroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(buildMyTab()) }
        libScroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(buildLibTab()) }
        content.addView(myScroll)
        content.addView(libScroll)
        col.addView(content, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = cardDrawable(30)
            tag = "bar"
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        for ((i, name) in listOf("Виджеты", "Каталог").withIndex()) {
            val b = Button(this).apply {
                text = name
                textSize = 14f
                setOnClickListener { selectTab(i) }
            }
            tabBtns.add(b)
            bar.addView(b, LinearLayout.LayoutParams(0, dp(44), 1f))
        }
        col.addView(bar, LinearLayout.LayoutParams(MATCH, WRAP).apply {
            setMargins(dp(16), 0, dp(16), dp(14))
        })

        rootView.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
        setContentView(rootView)
        appWallpaperBitmap = loadAppWallpaper()
        backdrop.setWallpaper(appWallpaperBitmap)
        backdrop.setStyle(wallpaperStyle)
        backdrop.set(BG, glassOn, glassPct / 100f, glassBlur.toFloat())
        selectTab(0)
        tintControls()
        refreshColorModeButtons()
        refreshColorPickers()
    }

    override fun onResume() {
        super.onResume()
        pendingUpdateInstallFile?.let {
            it.delete()
            pendingUpdateInstallFile = null
        }
        // Re-read the device palette when returning from Android theme settings.
        WidgetUpdater.render(this)
        refreshStatus()
        rebuildList()
    }

    override fun onDestroy() {
        cancelPendingLocationRequest()
        dismissBackupProgress()
        backupExecutor.shutdown()
        previewGeneration++
        previewExecutor.shutdownNow()
        super.onDestroy()
    }

    // ---------- Стиль ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun shape(fill: Int, radiusDp: Int, stroke: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
            if (stroke != 0) setStroke(dp(1), stroke)
        }

    /** Карточка: матовая, а при «жидком стекле» прозрачная с бликом и светлой кромкой. */
    private fun cardDrawable(radius: Int = 20): Drawable {
        if (!glassOn) return shape(alphaOf(BG, 0.7f), radius, TONE2)
        return GlassSurfaceDrawable(
            dp(radius + (glassPct / 12)).toFloat(), BG,
            glassPct / 100f, dp(1).toFloat(), glassTransparency / 100f,
            glassHighlights, glassReflections, glassEdge
        )
    }

    private fun styleBtn(b: Button, fill: Int, stroke: Int, radius: Int = 24) {
        val isGhost = fill == 0x00000000
        // Прозрачность регулируется у всех кнопок с изначально прозрачной/полупрозрачной заливкой.
        val adjustable = isGhost || Color.alpha(fill) < 255
        val baseFill = if (isGhost) TONE else fill
        val baseFillAlpha = if (isGhost) 1f else Color.alpha(fill) / 255f
        val visibility = if (adjustable) 1f - ghostTransparency / 100f else 1f
        val surfaceAlpha = (baseFillAlpha * visibility).coerceIn(0f, 1f)
        val effectiveFill = alphaOf(baseFill, surfaceAlpha)

        val t = if (glassOn) glassPct / 100f else 0f
        val glassTintAlpha = if (glassOn) (0.92f - 0.50f * t) else 1f
        val f = alphaOf(effectiveFill, surfaceAlpha * glassTintAlpha)
        // Прозрачность меняет заливку, но не контур: на 100% остаётся аккуратная
        // контурная кнопка, а не надпись без границ.
        val st = if (stroke == 0) 0 else {
            if (glassOn) alphaOf(0xFFFFFFFF.toInt(), 0.30f + 0.50f * t) else stroke
        }
        val buttonSurface: Drawable = if (glassOn) {
            GlassSurfaceDrawable(
                dp(radius).toFloat(), baseFill, t, dp(1).toFloat(),
                glassTransparency / 100f,
                glassHighlights, glassReflections, glassEdge,
                overallAlpha = if (adjustable) surfaceAlpha else 1f
            )
        } else shape(f, radius, st)
        b.background = RippleDrawable(ColorStateList.valueOf(0x22000000), buttonSurface, null)
        val textSurface = if (isGhost) BG else baseFill
        val textLuminance = (
            0.2126f * Color.red(textSurface) +
            0.7152f * Color.green(textSurface) +
            0.0722f * Color.blue(textSurface)
        ) / 255f
        b.setTextColor(if (textLuminance < 0.48f) 0xFFF9FAFB.toInt() else 0xFF1F2937.toInt())
        b.isAllCaps = false
        b.stateListAnimator = null
        b.tag = (if (isGhost) "ghost:" else "btn:") + radius
    }

    private fun btn(t: String, a: () -> Unit) = Button(this).apply {
        text = t
        textSize = 14f
        styleBtn(this, TONE, TONE2)
        setOnClickListener { a() }
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardDrawable()
        tag = "card"
        setPadding(dp(14), dp(12), dp(14), dp(14))
    }

    private fun lp(w: Int, h: Int, top: Int = 0) =
        LinearLayout.LayoutParams(w, h).apply { topMargin = dp(top) }

    private fun title(t: String) = TextView(this).apply {
        text = t
        textSize = 32f
        setTextColor(INK)
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    }

    private fun say(msg: String) = runOnUiThread { statusView.text = msg }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun versionName(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName?.takeIf { it.isNotBlank() } ?: "2.5.0"
    } catch (_: Exception) { "2.5.0" }

    private fun refreshStatus() {
        val info = packageManager.getPackageInfo(packageName, 0)
        val version = versionName()
        val cur = if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
        val city = Store.str(this, "city")
        cityBtn.text = if (city.isBlank()) "Определить город" else "$city · обновить"
        say("Версия $version · сборка $cur")
    }

    private fun widgetIds(cls: Class<*>): IntArray =
        AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this, cls))

    private fun libraryWidgetIds(): IntArray = LibraryWidget.allIds(this)

    private fun isLib(id: Int): Boolean = libraryWidgetIds().contains(id)

    private fun defFor(id: Int): Int {
        if (widgetIds(MyWidget::class.java).contains(id)) return Store.DEF_PHOTO
        val pr = Store.preset(this, id)
        if (pr != null && isLib(id)) return Library.theme(pr.type, pr.variant).bg
        return Store.DEF_FOLDER
    }

    private fun selectTab(i: Int) {
        currentTab = i
        myScroll.visibility = if (i == 0) View.VISIBLE else View.GONE
        libScroll.visibility = if (i == 1) View.VISIBLE else View.GONE
        for ((k, b) in tabBtns.withIndex()) {
            if (k == i) styleBtn(b, TONE, TONE2, 22) else styleBtn(b, 0x00000000, TONE2, 22)
        }
    }

    // ---------- Смена оформления «на лету» ----------

    private fun applyTheme() {
        val oi = INK
        val os = SUB
        computeTheme()
        updateSystemBars()
        backdrop.setWallpaper(appWallpaperBitmap)
        backdrop.setStyle(wallpaperStyle)
        backdrop.set(BG, glassOn, glassPct / 100f, glassBlur.toFloat())
        restyle(rootView, oi, os)
        refreshWallpaperStylePreviews()
        styleChips()
        selectTab(currentTab)
        tintControls()
        refreshColorModeButtons()
        refreshColorPickers()
    }

    private fun restyle(v: View, oi: Int, os: Int) {
        val tg = v.tag as? String
        if (v is Button) {
            if (tg != null && tg.startsWith("btn:")) styleBtn(v, TONE, TONE2, tg.substring(4).toInt())
            else if (tg != null && tg.startsWith("ghost:")) styleBtn(v, 0x00000000, TONE2, tg.substring(6).toInt())
        } else if (v is TextView) {
            if (v.currentTextColor == oi) v.setTextColor(INK)
            else if (v.currentTextColor == os) v.setTextColor(SUB)
        }
        if (tg == "card") v.background = cardDrawable()
        if (tg == "bar") v.background = cardDrawable(30)
        if (v is ViewGroup) for (i in 0 until v.childCount) restyle(v.getChildAt(i), oi, os)
    }

    private fun refreshWallpaperStylePreviews() {
        wallpaperStylePreviews.forEach { preview ->
            preview.tintColor = BG
            preview.isActiveStyle = preview.style == wallpaperStyle
            preview.invalidate()
        }
    }

    private fun refreshColorModeButtons() {
        val modes = listOf(COLOR_MODE_WALLPAPER, COLOR_MODE_SEPARATE, COLOR_MODE_BUTTONS)
        for ((index, button) in colorModeButtons.withIndex()) {
            val selected = modes.getOrNull(index) == colorMode
            styleBtn(button, if (selected) TONE else 0x00000000, TONE2, 14)
        }
    }

    private fun refreshColorPickers() {
        val wallpaperEnabled = colorMode != COLOR_MODE_BUTTONS
        val buttonsEnabled = colorMode != COLOR_MODE_WALLPAPER
        wallpaperPickerView?.apply {
            isEnabled = wallpaperEnabled
            alpha = if (wallpaperEnabled) 1f else 0.42f
        }
        wallpaperResetButton?.isEnabled = wallpaperEnabled
        buttonPickerView?.apply {
            isEnabled = buttonsEnabled
            alpha = if (buttonsEnabled) 1f else 0.42f
        }
        buttonResetButton?.isEnabled = buttonsEnabled
    }

    private fun tintControls() {
        glassSwitch.thumbTintList = ColorStateList.valueOf(INK)
        glassSwitch.trackTintList = ColorStateList.valueOf(TONE2)
        glassSeek.thumbTintList = ColorStateList.valueOf(INK)
        glassSeek.progressTintList = ColorStateList.valueOf(INK)
        glassSeek.progressBackgroundTintList = ColorStateList.valueOf(TONE2)
        ghostTransparencySeek.thumbTintList = ColorStateList.valueOf(INK)
        ghostTransparencySeek.progressTintList = ColorStateList.valueOf(INK)
        ghostTransparencySeek.progressBackgroundTintList = ColorStateList.valueOf(TONE2)
    }

    // ---------- Плавное разворачивание ----------

    private fun expand(v: View) {
        v.measure(
            View.MeasureSpec.makeMeasureSpec(resources.displayMetrics.widthPixels - dp(40), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val target = v.measuredHeight
        v.layoutParams.height = 0
        v.alpha = 0f
        v.visibility = View.VISIBLE
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 320
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val f = it.animatedValue as Float
                v.layoutParams.height = (target * f).toInt()
                v.alpha = f
                v.requestLayout()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(a: Animator) {
                    v.layoutParams.height = WRAP
                    v.requestLayout()
                }
            })
            start()
        }
    }

    private fun collapse(v: View) {
        val start = v.height
        ValueAnimator.ofFloat(1f, 0f).apply {
            duration = 260
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val f = it.animatedValue as Float
                v.layoutParams.height = (start * f).toInt()
                v.alpha = f
                v.requestLayout()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(a: Animator) {
                    v.visibility = View.GONE
                    v.layoutParams.height = WRAP
                    v.alpha = 1f
                }
            })
            start()
        }
    }

    // ---------- Вкладка «Мои виджеты» ----------

    private fun buildPanel(): LinearLayout {
        val p = card()
        p.visibility = View.GONE

        p.addView(label("Цвет обоев и кнопок"))
        p.addView(TextView(this).apply {
            text = "Связь цветов"
            textSize = 13f
            setTextColor(SUB)
            setPadding(dp(2), dp(6), 0, dp(4))
        })

        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        colorModeButtons.clear()
        val modeEntries = listOf(
            COLOR_MODE_WALLPAPER to "Обои → всё",
            COLOR_MODE_SEPARATE to "Раздельно",
            COLOR_MODE_BUTTONS to "Кнопки → всё"
        )
        for ((mode, caption) in modeEntries) {
            val modeButton = Button(this).apply {
                text = caption
                textSize = 10.5f
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(3), 0, dp(3), 0)
                setOnClickListener {
                    colorMode = mode
                    Store.setNum(this@MainActivity, "ui_color_mode", colorMode)
                    applyTheme()
                }
            }
            colorModeButtons.add(modeButton)
            modeRow.addView(modeButton, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                if (mode != COLOR_MODE_WALLPAPER) leftMargin = dp(4)
            })
        }
        p.addView(modeRow, lp(MATCH, WRAP, 2))

        p.addView(label("Цвет обоев"))
        val wallpaperPicker = ColorPickerView(this).apply { selectedColor = wallpaperColor }
        wallpaperPickerView = wallpaperPicker
        wallpaperPicker.onPick = { color ->
            wallpaperColor = color or 0xFF000000.toInt()
            Store.setNum(this, "ui_wallpaper_color", wallpaperColor)
            applyTheme()
        }
        p.addView(wallpaperPicker, LinearLayout.LayoutParams(MATCH, dp(160)))
        val wallpaperReset = btn("Сбросить цвет обоев") {
            wallpaperColor = DEF_WALLPAPER
            Store.setNum(this, "ui_wallpaper_color", wallpaperColor)
            wallpaperPicker.selectedColor = wallpaperColor
            applyTheme()
        }
        wallpaperResetButton = wallpaperReset
        p.addView(wallpaperReset, lp(MATCH, WRAP, 6))

        p.addView(label("Рисунок фона"))
        p.addView(TextView(this).apply {
            text = "Выбери фактуру интерфейса. Цвет обоев будет менять её оттенок, сохраняя рельеф и линии."
            textSize = 12f
            setTextColor(SUB)
            setPadding(dp(2), dp(3), dp(2), dp(7))
        })
        wallpaperStylePreviews.clear()
        val styleGrid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val styleEntries = listOf(
            BackdropView.STYLE_SAMPLE to "Образец",
            BackdropView.STYLE_TOPO to "Рельеф №1",
            BackdropView.STYLE_CARBON to "Техно №4",
            BackdropView.STYLE_FACETS to "Грани №6"
        )
        for (pair in styleEntries.chunked(2)) {
            val styleRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for ((style, caption) in pair) {
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    background = cardDrawable(14)
                    tag = "wallpaper_style_tile"
                    setPadding(dp(5), dp(5), dp(5), dp(7))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        wallpaperStyle = style
                        Store.setNum(this@MainActivity, "ui_wallpaper_style", style)
                        applyTheme()
                        toast("Фон: $caption")
                    }
                }
                val preview = BackdropPreviewView(this, style, BG).apply {
                    isActiveStyle = style == wallpaperStyle
                }
                wallpaperStylePreviews.add(preview)
                tile.addView(preview, LinearLayout.LayoutParams(MATCH, dp(88)))
                tile.addView(TextView(this).apply {
                    text = caption
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setTextColor(INK)
                    setPadding(0, dp(5), 0, 0)
                }, lp(MATCH, WRAP, 0))
                styleRow.addView(tile, LinearLayout.LayoutParams(0, WRAP, 1f).apply {
                    if (style != pair.first().first) leftMargin = dp(7)
                })
            }
            styleGrid.addView(styleRow, lp(MATCH, WRAP, 6))
        }
        p.addView(styleGrid, lp(MATCH, WRAP, 2))
        p.addView(btn("Загрузить своё изображение") { appWallpaperDialog() }, lp(MATCH, WRAP, 8))

        p.addView(label("Цвет кнопок"))
        val buttonPicker = ColorPickerView(this).apply { selectedColor = uiColor }
        buttonPickerView = buttonPicker
        buttonPicker.onPick = { color ->
            uiColor = color or 0xFF000000.toInt()
            Store.setNum(this, "ui_color", uiColor)
            applyTheme()
        }
        p.addView(buttonPicker, LinearLayout.LayoutParams(MATCH, dp(160)))
        val buttonReset = btn("Сбросить цвет кнопок") {
            uiColor = DEF_UI
            Store.setNum(this, "ui_color", uiColor)
            buttonPicker.selectedColor = uiColor
            applyTheme()
        }
        buttonResetButton = buttonReset
        p.addView(buttonReset, lp(MATCH, WRAP, 6))

        p.addView(label("Прозрачность прозрачных кнопок"))
        val ghostTransparencyLabel = TextView(this).apply {
            text = "$ghostTransparency%"
            textSize = 13f
            setTextColor(SUB)
            setPadding(dp(4), dp(4), 0, 0)
        }
        ghostTransparencySeek = SeekBar(this).apply {
            max = 20
            progress = ghostTransparency / 5
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    ghostTransparency = progress * 5
                    Store.setNum(this@MainActivity, "ui_ghost_transparency", ghostTransparency)
                    ghostTransparencyLabel.text = "$ghostTransparency%"
                    applyTheme()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        p.addView(ghostTransparencyLabel)
        p.addView(ghostTransparencySeek)
        p.addView(TextView(this).apply {
            text = "0% — заливка видна полностью. 100% — заливка скрыта, одинаковый контур остаётся."
            textSize = 11f
            setTextColor(SUB)
            setPadding(dp(4), 0, dp(4), dp(4))
        })

        val sw = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        sw.addView(
            TextView(this).apply { text = "Эффект жидкого стекла"; textSize = 15f; setTextColor(INK) },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        glassRow = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (glassOn) View.VISIBLE else View.GONE
        }
        glassLabel = TextView(this).apply {
            text = "Выраженность стекла: $glassPct%"
            textSize = 13f
            setTextColor(SUB)
            setPadding(0, dp(8), 0, 0)
        }
        glassSeek = SeekBar(this).apply {
            max = 20
            progress = glassPct / 5
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, pr: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    glassPct = pr * 5
                    glassLabel.text = "Выраженность стекла: $glassPct%"
                    Store.setNum(this@MainActivity, "ui_glass", glassPct)
                    applyTheme()
                }

                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        glassRow.addView(glassLabel)
        glassRow.addView(glassSeek)

        glassSwitch = Switch(this).apply {
            isChecked = glassOn
            setOnCheckedChangeListener { _, on ->
                glassOn = on
                Store.setNum(this@MainActivity, "ui_glass_on", if (on) 1 else 0)
                if (on) expand(glassRow) else collapse(glassRow)
                applyTheme()
            }
        }
        sw.addView(glassSwitch)
        p.addView(sw, lp(MATCH, WRAP, 16))
        p.addView(glassRow, lp(MATCH, WRAP, 0))

        p.addView(label("Виджеты и приложение"))
        p.addView(btn("Конструктор Liquid Glass") { showGlassConstructor() })
        p.addView(btn("Подключить музыкальный плеер") { MusicSessions.requestAccess(this) }, lp(MATCH, WRAP, 8))
        p.addView(btn("Создать резервную копию") { createBackupPicker() }, lp(MATCH, WRAP, 8))
        p.addView(btn("Восстановить резервную копию") {
            AlertDialog.Builder(this)
                .setTitle("Восстановить данные?")
                .setMessage("Текущие настройки будут заменены данными из архива. Сначала сохрани отдельную резервную копию текущего состояния.")
                .setPositiveButton("Продолжить") { _, _ -> restoreBackupPicker() }
                .setNegativeButton("Отмена", null)
                .show()
        }, lp(MATCH, WRAP, 8))
        p.addView(TextView(this).apply {
            text = "Копируются настройки и изображения. Расположение виджетов на рабочем столе Android не переносится."
            textSize = 12f
            setTextColor(SUB)
            setPadding(dp(4), dp(6), dp(4), 0)
        }, lp(MATCH, WRAP, 4))
        return p
    }

    private fun buildMyTab(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
        }

        // Верхняя часть повторяет макет: название и версия слева,
        // две самостоятельные кнопки действий справа.
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val heading = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        heading.addView(title("My Widgets").apply { textSize = 25f })
        statusView = TextView(this).apply {
            textSize = 12f
            setTextColor(SUB)
            setPadding(dp(2), dp(3), 0, 0)
        }
        heading.addView(statusView)
        head.addView(heading, LinearLayout.LayoutParams(0, WRAP, 1f))

        val headerActions = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        headerActions.addView(btn("Дизайн") {
            if (panel.visibility == View.VISIBLE) collapse(panel) else expand(panel)
        }.apply { textSize = 12f }, LinearLayout.LayoutParams(dp(116), dp(38)))
        headerActions.addView(btn("Обновление") { checkUpdate() }.apply {
            textSize = 12f
        }, LinearLayout.LayoutParams(dp(116), dp(38)).apply { topMargin = dp(6) })
        head.addView(headerActions)
        box.addView(head)

        cityBtn = Button(this).apply {
            textSize = 11f
            setPadding(dp(12), 0, dp(12), 0)
            styleBtn(this, 0x00000000, TONE2, 18)
            setOnClickListener { requestLocation() }
        }
        box.addView(cityBtn, LinearLayout.LayoutParams(WRAP, dp(32)).apply {
            topMargin = dp(7)
        })

        panel = buildPanel()
        box.addView(panel, lp(MATCH, WRAP, 12))

        box.addView(TextView(this).apply {
            text = "Виджеты"
            textSize = 13f
            setTextColor(SUB)
            setPadding(dp(4), dp(20), 0, dp(7))
        })
        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(listBox)

        val info = card()
        info.addView(TextView(this).apply {
            text = "Информация"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(INK)
        })
        info.addView(TextView(this).apply {
            text = "Чтобы добавить виджет на рабочий стол, удерживай пустое место → «Виджеты» → My Widgets. Дизайн и настройки выбранного виджета доступны в его карточке."
            textSize = 12f
            setTextColor(SUB)
            setPadding(0, dp(5), 0, 0)
        })
        box.addView(info, lp(MATCH, WRAP, 14))
        return box
    }

    private fun openWidgetAppearanceEditor(id: Int) {
        val preset = Store.preset(this, id)
        if (preset != null) {
            elementEditorDialog(id)
            return
        }

        val isFolder = widgetIds(FolderWidget::class.java).contains(id)
        val options = if (isFolder) {
            arrayOf("Цвет", "Фон", "Порядок приложений")
        } else {
            arrayOf("Цвет", "Фото / фон")
        }
        AlertDialog.Builder(this)
            .setTitle("Редактор оформления")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> colorDialog(id)
                    1 -> bgDialog(id)
                    2 -> if (isFolder) appsDialog(id)
                }
            }
            .show()
    }

    private fun rebuildList() {
        listBox.removeAllViews()
        val folders = widgetIds(FolderWidget::class.java)
        val photos = widgetIds(MyWidget::class.java)
        val libs = libraryWidgetIds()
        val qrWidgets = QrWidget.ids(this)
        if (folders.isEmpty() && photos.isEmpty() && libs.isEmpty() && qrWidgets.isEmpty()) {
            listBox.addView(TextView(this).apply {
                text = "Виджетов на рабочем столе пока нет."
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(4), 0, 0, 0)
            })
            return
        }

        for (id in folders) {
            listBox.addView(
                row(
                    "Папка",
                    listOf(
                        "Цвет" to { colorDialog(id) },
                        "Фото" to { bgDialog(id) },
                        "Приложения" to { appsDialog(id) },
                        "Редактор оформления" to { openWidgetAppearanceEditor(id) }
                    ),
                    previewRenderer = { LibRender.render(this, 0, Library.T_FOLDER, 0, 240, 110) }
                ),
                lp(MATCH, WRAP, 10)
            )
        }

        for (id in photos) {
            listBox.addView(
                row(
                    "Фото и часы",
                    listOf(
                        "Цвет" to { colorDialog(id) },
                        "Фото" to { bgDialog(id) },
                        "Редактор оформления" to { openWidgetAppearanceEditor(id) }
                    ),
                    previewRenderer = { LibRender.render(this, 0, Library.T_PHOTO, 0, 180, 110) }
                ),
                lp(MATCH, WRAP, 10)
            )
        }

        for (id in qrWidgets) {
            listBox.addView(
                row(
                    "QR-сканер",
                    listOf("Открыть" to { startActivity(Intent(this, QrScanActivity::class.java)) }),
                    iconOverride = "▦"
                ),
                lp(MATCH, WRAP, 10)
            )
        }

        for (id in libs) {
            val preset = Store.preset(this, id)
            val type = preset?.type ?: Library.T_BATTERY
            val variant = preset?.variant ?: 0
            val acts = mutableListOf<Pair<String, () -> Unit>>(
                "Сменить вид" to {
                    libTarget = id
                    libType = type
                    styleChips()
                    updateBanner()
                    rebuildGrid()
                    selectTab(1)
                },
                "Цвет" to { colorDialog(id) },
                "Элементы" to { elementEditorDialog(id) }
            )
            when (type) {
                Library.T_MUSIC -> acts.add("Подключить" to { MusicSessions.requestAccess(this) })
                Library.T_PHOTO -> acts.add("Фото" to { bgDialog(id) })
                Library.T_NOTE -> acts.add("Настроить" to { noteDialog(id) })
                Library.T_DAYS -> acts.add("Настроить" to { dayDialog(id) })
                Library.T_FOLDER, Library.T_APPS -> acts.add("Приложения" to { appsDialog(id) })
            }
            val typeName = when (type) {
                Library.T_CONNECTIVITY -> "Интернет"
                else -> Library.types.getOrNull(Library.typeIds.indexOf(type)) ?: "Виджет"
            }
            val previewSize = when (Library.preferredProfile(type, variant)) {
                "folder42" -> 240 to 110
                "wide" -> 180 to 110
                "tall" -> 110 to 180
                else -> 150 to 150
            }
            listBox.addView(
                row(
                    typeName,
                    acts,
                    previewRenderer = {
                        LibRender.render(this, id, type, variant, previewSize.first, previewSize.second)
                    }
                ),
                lp(MATCH, WRAP, 10)
            )
        }
    }

    private fun widgetGlyph(title: String): String = when {
        title.contains("QR", true) -> "▦"
        title.contains("пап", true) -> "▣"
        title.contains("фото", true) -> "▧"
        title.contains("батар", true) -> "▰"
        title.contains("час", true) || title.contains("аналог", true) -> "◷"
        title.contains("погод", true) -> "☀"
        title.contains("календар", true) -> "▦"
        title.contains("замет", true) -> "✎"
        title.contains("дней", true) -> "◷"
        title.contains("музык", true) -> "♫"
        title.contains("интернет", true) -> "◉"
        title.contains("памят", true) -> "▤"
        title.contains("хранили", true) -> "▥"
        title.contains("фокус", true) -> "✦"
        else -> "◇"
    }

    private fun row(
        title: String,
        acts: List<Pair<String, () -> Unit>>,
        previewRenderer: (() -> android.graphics.Bitmap?)? = null,
        iconOverride: String? = null
    ): LinearLayout {
        val c = card().apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        if (previewRenderer != null) {
            val frame = FrameLayout(this).apply {
                background = shape(alphaOf(BG, 0.12f), 12, TONE2)
                clipToOutline = true
            }
            val image = ImageView(this).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(2), dp(2), dp(2), dp(2))
                contentDescription = "Миниатюра виджета: $title"
            }
            frame.addView(image, FrameLayout.LayoutParams(MATCH, MATCH))
            left.addView(frame, LinearLayout.LayoutParams(dp(96), dp(68)))
            previewExecutor.execute {
                val bitmap = try { previewRenderer() } catch (_: Exception) { null }
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && image.isAttachedToWindow && bitmap != null) {
                        image.setImageBitmap(bitmap)
                    } else {
                        bitmap?.recycle()
                    }
                }
            }
        } else {
            val icon = TextView(this).apply {
                text = iconOverride ?: widgetGlyph(title)
                textSize = 31f
                gravity = Gravity.CENTER
                setTextColor(INK)
                background = shape(alphaOf(TONE, 0.18f), 20, TONE2)
            }
            left.addView(icon, LinearLayout.LayoutParams(dp(64), dp(64)))
        }

        left.addView(TextView(this).apply {
            text = title
            textSize = 11f
            maxLines = 2
            gravity = Gravity.CENTER
            setTextColor(INK)
            setPadding(0, dp(5), 0, dp(3))
        }, LinearLayout.LayoutParams(MATCH, WRAP))

        val colorAction = acts.firstOrNull { it.first == "Цвет" }
        if (colorAction != null) {
            left.addView(Button(this).apply {
                text = "Цвет"
                textSize = 11f
                minWidth = 0
                setPadding(dp(8), 0, dp(8), 0)
                styleBtn(this, 0x00000000, TONE2, 16)
                setOnClickListener { colorAction.second() }
            }, LinearLayout.LayoutParams(MATCH, dp(34)).apply { topMargin = dp(4) })
        }
        c.addView(left, LinearLayout.LayoutParams(dp(104), WRAP))

        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val visibleActions = acts.filterNot { it.first == "Цвет" }
        for ((i, action) in visibleActions.withIndex()) {
            val label = when (action.first) {
                "Сменить вид" -> "Выбрать дизайн"
                "Элементы" -> "Редактор оформления"
                "Приложения" -> "Порядок приложений"
                "Подключить" -> "Подключить плеер"
                "Открыть" -> "Открыть сканер"
                else -> action.first
            }
            right.addView(Button(this).apply {
                text = label
                textSize = 11f
                minHeight = 0
                setPadding(dp(8), 0, dp(8), 0)
                styleBtn(this, if (label == "Редактор оформления") TONE else 0x00000000, TONE2, 16)
                setOnClickListener { action.second() }
            }, LinearLayout.LayoutParams(MATCH, dp(38)).apply {
                if (i > 0) topMargin = dp(6)
            })
        }
        c.addView(right, LinearLayout.LayoutParams(0, WRAP, 1f).apply {
            leftMargin = dp(12)
        })
        return c
    }

    // ---------- Вкладка «Библиотека» ----------

    private fun label(t: String) = TextView(this).apply {
        text = t
        textSize = 12f
        setTextColor(SUB)
        setPadding(dp(4), dp(12), 0, dp(6))
    }

    private fun chipRow(names: List<String>, store: MutableList<Button>, onPick: (Int) -> Unit): View {
        val sv = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((i, name) in names.withIndex()) {
            val b = Button(this).apply {
                text = name
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(14), 0, dp(14), 0)
                setOnClickListener { onPick(i) }
            }
            store.add(b)
            line.addView(b, LinearLayout.LayoutParams(WRAP, dp(38)).apply {
                if (i > 0) leftMargin = dp(6)
            })
        }
        sv.addView(line)
        return sv
    }

    private fun buildLibTab(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(20))
        }
        box.addView(title("Каталог"))
        box.addView(TextView(this).apply {
            text = "${(Library.types.size - 1) * Library.VARIANTS + 1} вариантов: " +
                "${Library.types.size - 1} типов виджетов по ${Library.VARIANTS} видов и отдельный QR-сканер"
            textSize = 13f
            setTextColor(SUB)
            setPadding(0, dp(4), 0, dp(6))
        })

        box.addView(label("Тип виджета"))
        box.addView(chipRow(Library.types, chipBtns) { libType = Library.typeIds[it]; styleChips(); updateBanner(); rebuildGrid() })
        styleChips()

        val banner = card()
        bannerText = TextView(this).apply { textSize = 13f; setTextColor(INK) }
        bannerCancel = Button(this).apply {
            text = "Отмена"
            textSize = 12f
            styleBtn(this, TONE, TONE2, 20)
            setOnClickListener { libTarget = 0; updateBanner() }
        }
        banner.addView(bannerText)
        banner.addView(bannerCancel, lp(WRAP, dp(38), 8))
        box.addView(banner, lp(MATCH, WRAP, 14))

        box.addView(label("Выбери вид"))
        gridBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(gridBox)
        updateBanner()
        rebuildGrid()
        return box
    }

    private fun styleChips() {
        for ((i, b) in chipBtns.withIndex()) {
            val selected = Library.typeIds.getOrNull(i) == libType
            b.text = (if (selected) "✓ " else "") + Library.types[i]
            b.isSelected = selected
            b.typeface = Typeface.create("sans-serif", if (selected) Typeface.BOLD else Typeface.NORMAL)
            styleBtn(b, if (selected) TONE else 0x00000000, TONE2, 19)
        }
    }

    private fun updateBanner() {
        if (libType == Library.T_QR) {
            bannerText.text = "Отдельный квадратный QR-сканер. Нажми на карточку ниже, чтобы добавить его на рабочий стол."
            bannerCancel.visibility = View.GONE
        } else if (libTarget == 0) {
            bannerText.text = "Нажми на понравившийся вид, и виджет появится на рабочем столе " +
                "(лаунчер попросит подтвердить). Цвет потом меняется кнопкой «Цвет»."
            bannerCancel.visibility = View.GONE
        } else {
            bannerText.text = "Новый вид для виджета #$libTarget: нажми на понравившийся."
            bannerCancel.visibility = View.VISIBLE
        }
    }

    private fun rebuildGrid() {
        val generation = ++previewGeneration
        gridBox.removeAllViews()
        val tileWidth = ((resources.displayMetrics.widthPixels - dp(40)) / 2).coerceAtLeast(dp(96))

        if (libType == Library.T_QR) {
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(0xFF8B5CF6.toInt(), 0xFF4F46E5.toInt(), 0xFF0284C7.toInt())
                ).apply {
                    cornerRadius = dp(24).toFloat()
                }
                setOnClickListener {
                    if (libTarget != 0) toast("QR-сканер добавляется отдельно, его нельзя назначить вместо обычного виджета")
                    else pinQrWidget()
                }
                addView(ImageView(this@MainActivity).apply {
                    setImageResource(R.drawable.ic_qr_widget)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    contentDescription = "QR-сканер"
                }, LinearLayout.LayoutParams(dp(76), dp(76)))
                addView(TextView(this@MainActivity).apply {
                    text = "QR-сканер"
                    textSize = 14f
                    setTextColor(Color.WHITE)
                    typeface = Typeface.DEFAULT_BOLD
                    setPadding(0, dp(8), 0, 0)
                })
            }
            gridBox.addView(tile, LinearLayout.LayoutParams(tileWidth, tileWidth))
            return
        }

        // Разные пропорции раскладываются каскадом в две независимые колонки.
        // Так короткая карточка не оставляет пустую полосу под собой из-за
        // соседней высокой карточки, как это происходило при раскладке рядами.
        val columns = Array(2) { LinearLayout(this).apply { orientation = LinearLayout.VERTICAL } }
        val columnHeights = intArrayOf(0, 0)

        for (idx in 0 until Library.VARIANTS) {
            val profile = Library.preferredProfile(libType, idx)
            val (profileW, profileH) = when (profile) {
                "folder42" -> 240 to 110
                "wide" -> 180 to 110
                "tall" -> 110 to 180
                else -> 150 to 150
            }

            // У заметок и счётчика дней вертикальные макеты в каталоге
            // показываем чуть шире, чтобы миниатюры не выглядели чрезмерно узкими.
            // Размер добавляемого на рабочий стол виджета не меняется.
            val (previewW, previewH) = if (
                (libType == Library.T_NOTE || libType == Library.T_DAYS) && profile == "tall"
            ) {
                150 to 180
            } else {
                profileW to profileH
            }

            val previewHeight = (tileWidth * previewH.toFloat() / previewW.toFloat()).toInt()
            val targetColumn = if (columnHeights[0] <= columnHeights[1]) 0 else 1
            val iv = ImageView(this).apply {
                scaleType = ImageView.ScaleType.FIT_XY
                contentDescription = "${Library.types.getOrNull(Library.typeIds.indexOf(libType)) ?: "Виджет"}, вариант ${idx + 1}"
                setOnClickListener { onPreset(libType, idx) }
            }
            val type = libType
            previewExecutor.execute {
                if (generation != previewGeneration || isFinishing) return@execute
                val bitmap = try {
                    LibRender.render(this, 0, type, idx, previewW, previewH)
                } catch (_: Exception) {
                    null
                }
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && generation == previewGeneration && iv.parent != null) {
                        iv.setImageBitmap(bitmap)
                    } else {
                        bitmap?.recycle()
                    }
                }
            }

            columns[targetColumn].addView(iv, LinearLayout.LayoutParams(MATCH, previewHeight))
            columnHeights[targetColumn] += previewHeight
        }

        val pair = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(columns[0], LinearLayout.LayoutParams(0, WRAP, 1f))
            addView(columns[1], LinearLayout.LayoutParams(0, WRAP, 1f))
        }
        gridBox.addView(pair, LinearLayout.LayoutParams(MATCH, WRAP))
    }

    private fun onPreset(type: Int, variant: Int) {
        if (libTarget != 0) {
            Store.setPreset(this, libTarget, type, variant)
            Store.clearColor(this, libTarget)
            WidgetUpdater.render(this)
            libTarget = 0
            updateBanner()
            toast("Вид применён")
            selectTab(0)
            rebuildList()
            return
        }
        Store.setPending(this, type, variant)
        // Размер выбирается автоматически под композицию выбранного макета.
        val provider = when (Library.preferredProfile(type, variant)) {
            "wide" -> LibraryWidgetWide::class.java
            "tall" -> LibraryWidgetTall::class.java
            "folder42" -> LibraryWidgetFolder24::class.java
            "large" -> LibraryWidgetLarge::class.java
            else -> LibraryWidget::class.java
        }
        val sizeLabel = when (provider) {
            LibraryWidgetWide::class.java -> "3×2"
            LibraryWidgetLarge::class.java -> "4×4"
            LibraryWidgetTall::class.java -> "2×3"
            LibraryWidgetFolder24::class.java -> "4×2"
            else -> "2×2"
        }
        val mgr = AppWidgetManager.getInstance(this)
        if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(this, provider), null, null)
        } else {
            toast("Добавь виджет «Из библиотеки — $sizeLabel» вручную — дизайн уже выбран")
        }
    }

    // ---------- Конструктор Liquid Glass ----------

    private fun showGlassConstructor() {
        glassOn = true
        if (::glassSwitch.isInitialized && !glassSwitch.isChecked) glassSwitch.isChecked = true
        if (::glassRow.isInitialized) glassRow.visibility = View.VISIBLE
        Store.setNum(this, "ui_glass_on", 1)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(8))
        }
        val preview = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF3B82F6.toInt(), 0xFF8B5CF6.toInt(), 0xFFEC4899.toInt())
            ).also { it.cornerRadius = dp(24).toFloat() }
        }
        val surface = TextView(this).apply {
            text = "14:37\nMy Widgets · Liquid Glass"
            gravity = Gravity.CENTER
            textSize = 20f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        preview.addView(surface, FrameLayout.LayoutParams(MATCH, MATCH).apply { setMargins(dp(10), dp(10), dp(10), dp(10)) })
        content.addView(preview, LinearLayout.LayoutParams(MATCH, dp(116)))

        fun repaint() {
            surface.background = GlassSurfaceDrawable(
                dp(20).toFloat(), 0xFF9AC8FF.toInt(), glassPct / 100f, dp(1).toFloat(),
                glassTransparency / 100f, glassHighlights, glassReflections, glassEdge
            )
            backdrop.set(BG, glassOn, glassPct / 100f, glassBlur.toFloat())
        }
        fun slider(name: String, current: Int, maxValue: Int, suffix: String, onChange: (Int) -> Unit) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val label = TextView(this).apply {
                text = "$name: $current$suffix"
                textSize = 13f
                setTextColor(INK)
            }
            val seek = SeekBar(this).apply {
                max = maxValue
                progress = current.coerceIn(0, maxValue)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                        if (!fromUser) return
                        label.text = "$name: $progress$suffix"
                        onChange(progress)
                        repaint()
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            }
            row.addView(label)
            row.addView(seek)
            content.addView(row, lp(MATCH, WRAP, 6))
        }
        slider("Сила стекла", glassPct, 100, "%") {
            glassPct = it; Store.setNum(this, "ui_glass", it)
        }
        slider("Прозрачность", glassTransparency, 95, "%") {
            glassTransparency = it.coerceAtLeast(8); Store.setNum(this, "ui_glass_transparency", glassTransparency)
        }
        slider("Размытие фона", glassBlur, 30, " px") {
            glassBlur = it; Store.setNum(this, "ui_glass_blur", it)
        }
        fun toggle(text: String, checked: Boolean, key: String, update: (Boolean) -> Unit) {
            val sw = Switch(this).apply {
                this.text = text
                isChecked = checked
                setTextColor(INK)
                setOnCheckedChangeListener { _, on ->
                    Store.setNum(this@MainActivity, key, if (on) 1 else 0)
                    update(on)
                    repaint()
                }
            }
            content.addView(sw, lp(MATCH, WRAP, 4))
        }
        toggle("Верхние блики", glassHighlights, "ui_glass_highlights") { glassHighlights = it }
        toggle("Диагональные отражения", glassReflections, "ui_glass_reflections") { glassReflections = it }
        toggle("Стеклянная кромка", glassEdge, "ui_glass_edge") { glassEdge = it }
        repaint()
        val scroll = ScrollView(this).apply { addView(content) }
        AlertDialog.Builder(this)
            .setTitle("Конструктор Liquid Glass")
            .setView(scroll)
            .setPositiveButton("Готово") { _, _ -> applyTheme() }
            .setNeutralButton("Сбросить") { _, _ ->
                glassPct = 50; glassTransparency = 68; glassBlur = 12
                glassHighlights = true; glassReflections = true; glassEdge = true; glassOn = true
                Store.setNum(this, "ui_glass", glassPct)
                Store.setNum(this, "ui_glass_transparency", glassTransparency)
                Store.setNum(this, "ui_glass_blur", glassBlur)
                Store.setNum(this, "ui_glass_highlights", 1)
                Store.setNum(this, "ui_glass_reflections", 1)
                Store.setNum(this, "ui_glass_edge", 1)
                Store.setNum(this, "ui_glass_on", 1)
                applyTheme()
            }
            .setNegativeButton("Закрыть") { _, _ -> applyTheme() }
            .show()
    }

    // ---------- Редактор элементов виджета ----------

    private fun elementEditorDialog(id: Int) {
        val preset = Store.preset(this, id) ?: return
        val baseTheme = Library.theme(preset.type, preset.variant)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(8))
        }
        val preview = ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Предпросмотр оформления виджета"
            background = shape(0x14000000, 18)
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        content.addView(preview, LinearLayout.LayoutParams(MATCH, dp(142)))

        val tabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        content.addView(tabRow, lp(MATCH, WRAP, 10))
        val controls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(controls, lp(MATCH, WRAP, 8))
        val scroll = ScrollView(this).apply { addView(content) }
        val tabNames = listOf("Текст", "Иконка", "Фон", "Рамка")
        var activeTab = 0

        fun refreshPreview() {
            try {
                preview.setImageBitmap(LibRender.render(this, id, preset.type, preset.variant, 240, 150))
            } catch (_: Exception) {
                preview.setImageDrawable(null)
            }
        }

        fun section(name: String) {
            controls.addView(TextView(this).apply {
                text = name
                textSize = 14f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(INK)
                setPadding(dp(2), dp(9), 0, dp(3))
            }, lp(MATCH, WRAP, 2))
        }

        fun colorControl(label: String, key: String, defaultColor: Int) {
            val current = Store.num(this, key, defaultColor)
            controls.addView(btn(label) {
                showColorDialog(label, Store.num(this, key, current)) { color ->
                    Store.setNum(this, key, color)
                    WidgetUpdater.render(this)
                    refreshPreview()
                }
            }, lp(MATCH, WRAP, 5))
        }

        fun sliderControl(label: String, key: String, minValue: Int, maxValue: Int, defaultValue: Int, suffix: String = "") {
            val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val value = Store.num(this, key, defaultValue).coerceIn(minValue, maxValue)
            val valueLabel = TextView(this).apply {
                text = "$label: $value$suffix"
                textSize = 12f
                setTextColor(SUB)
            }
            val seek = SeekBar(this).apply {
                max = maxValue - minValue
                progress = value - minValue
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                        if (!fromUser) return
                        val selected = progress + minValue
                        valueLabel.text = "$label: $selected$suffix"
                        Store.setNum(this@MainActivity, key, selected)
                        WidgetUpdater.render(this@MainActivity)
                        refreshPreview()
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })
            }
            row.addView(valueLabel)
            row.addView(seek)
            controls.addView(row, lp(MATCH, WRAP, 4))
        }

        fun renderTab(index: Int) {
            activeTab = index
            tabRow.removeAllViews()
            for ((i, name) in tabNames.withIndex()) {
                val tab = btn(name) { renderTab(i) }
                tab.textSize = 11f
                styleBtn(tab, if (i == activeTab) TONE else 0x00000000, TONE2, 12)
                tabRow.addView(tab, LinearLayout.LayoutParams(0, dp(40), 1f).apply {
                    if (i > 0) leftMargin = dp(3)
                })
            }
            controls.removeAllViews()
            when (index) {
                0 -> {
                    section("Текст")
                    colorControl("Цвет текста", "elem_text_color_$id", baseTheme.fg)
                    sliderControl("Размер текста", "elem_text_scale_$id", 75, 135, 100, "%")
                }
                1 -> {
                    section("Иконки и акценты")
                    colorControl("Цвет иконок и акцентов", "elem_icon_color_$id", baseTheme.accent)
                }
                2 -> {
                    section("Фон виджета")
                    val bgDefault = Store.colorOf(this, id, baseTheme.bg)
                    colorControl("Цвет фона", "elem_bg_color_$id", bgDefault)
                    sliderControl("Прозрачность фона", "elem_bg_alpha_$id", 15, 100, 100, "%")
                    sliderControl("Скругление углов", "elem_radius_$id", 6, 40, 22, " dp")
                }
                3 -> {
                    section("Рамка и глубина")
                    colorControl("Цвет рамки", "elem_border_color_$id", baseTheme.accent)
                    sliderControl("Толщина рамки", "elem_border_width_$id", 0, 6, 0, " dp")
                    val shadow = Switch(this).apply {
                        text = "Мягкая тень"
                        setTextColor(INK)
                        isChecked = Store.num(this@MainActivity, "elem_shadow_$id", 0) == 1
                        setOnCheckedChangeListener { _, checked ->
                            Store.setNum(this@MainActivity, "elem_shadow_$id", if (checked) 1 else 0)
                            WidgetUpdater.render(this@MainActivity)
                            refreshPreview()
                        }
                    }
                    controls.addView(shadow, lp(MATCH, WRAP, 4))
                }
            }
            controls.addView(btn("Сбросить настройки оформления") {
                val defaultBg = Store.colorOf(this, id, baseTheme.bg)
                val defaultText = if (Color.alpha(defaultBg) < 0x80 || lum(defaultBg) >= 0.5f) 0xFF1F2937.toInt() else Color.WHITE
                Store.setNum(this, "elem_bg_color_$id", defaultBg)
                Store.setNum(this, "elem_text_color_$id", if (Store.has(this, "color_$id")) defaultText else baseTheme.fg)
                Store.setNum(this, "elem_icon_color_$id", baseTheme.accent)
                Store.setNum(this, "elem_border_color_$id", baseTheme.accent)
                Store.setNum(this, "elem_text_scale_$id", 100)
                Store.setNum(this, "elem_bg_alpha_$id", 100)
                Store.setNum(this, "elem_radius_$id", 22)
                Store.setNum(this, "elem_border_width_$id", 0)
                Store.setNum(this, "elem_shadow_$id", 0)
                WidgetUpdater.render(this)
                refreshPreview()
                renderTab(activeTab)
                toast("Оформление сброшено")
            }, lp(MATCH, WRAP, 12))
        }

        refreshPreview()
        renderTab(0)
        AlertDialog.Builder(this)
            .setTitle("Редактор элементов · #$id")
            .setView(scroll)
            .setPositiveButton("Готово", null)
            .show()
    }

    private fun addSettingSlider(box: LinearLayout, name: String, current: Int, range: Int, suffix: String, onChange: (Int) -> Unit) {
        val label = TextView(this).apply { text = "$name: $current$suffix"; textSize = 13f; setTextColor(INK) }
        val seek = SeekBar(this).apply {
            max = range
            progress = current.coerceIn(0, range)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) { label.text = "$name: $progress$suffix"; onChange(progress) }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        box.addView(label); box.addView(seek)
    }

    private fun pinQrWidget() {
        val manager = AppWidgetManager.getInstance(this)
        val component = ComponentName(this, QrWidget::class.java)
        if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(component, null, null)
        } else {
            toast("Открой список виджетов Android → My Widgets → QR-сканер")
        }
    }

    // ---------- Настройка содержимого виджетов из библиотеки ----------

    private fun padded(v: View): View = LinearLayout(this).apply {
        setPadding(dp(20), dp(8), dp(20), 0)
        addView(v, LinearLayout.LayoutParams(MATCH, WRAP))
    }

    private fun noteDialog(id: Int) {
        val ctx = this
        val et = EditText(ctx).apply {
            setText(Store.str(ctx, "note_$id"))
            minLines = 3
            gravity = Gravity.TOP
        }
        AlertDialog.Builder(ctx)
            .setTitle("Заметка")
            .setView(padded(et))
            .setPositiveButton("Сохранить") { _, _ ->
                Store.setStr(ctx, "note_$id", et.text.toString())
                WidgetUpdater.render(ctx)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun dayDialog(id: Int) {
        val ctx = this
        val et = EditText(ctx).apply {
            hint = "Название, например «Отпуск»"
            setSingleLine()
            setText(Store.str(ctx, "dt_$id"))
        }
        AlertDialog.Builder(ctx)
            .setTitle("Счётчик дней")
            .setView(padded(et))
            .setPositiveButton("Дальше: дата") { _, _ ->
                Store.setStr(ctx, "dt_$id", et.text.toString().trim())
                val epoch = Store.long(ctx, "dd_$id", 0L)
                val d = if (epoch == 0L) java.time.LocalDate.now() else java.time.LocalDate.ofEpochDay(epoch)
                DatePickerDialog(ctx, { _, y, m, day ->
                    Store.setLong(ctx, "dd_$id", java.time.LocalDate.of(y, m + 1, day).toEpochDay())
                    Store.setLong(ctx, "ds_$id", java.time.LocalDate.now().toEpochDay())
                    WidgetUpdater.render(ctx)
                }, d.year, d.monthValue - 1, d.dayOfMonth).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // ---------- Цвет виджета ----------

    private fun colorDialog(id: Int) {
        val def = defFor(id)
        showColorDialog(
            "Цвет виджета",
            Store.colorOf(this, id, Store.num(this, "elem_bg_color_$id", def)),
            onPick = { color ->
                Store.setColor(this, id, color)
                Store.setNum(this, "elem_bg_color_$id", color)
                WidgetUpdater.render(this)
                rebuildList()
            },
            onReset = {
                Store.clearColor(this, id)
                Store.removeKey(this, "elem_bg_color_$id")
                WidgetUpdater.render(this)
                rebuildList()
            }
        )
    }

    private fun allColorDialog() {
        showColorDialog("Цвет всех виджетов", Store.DEF_FOLDER) { c ->
            for (id in widgetIds(FolderWidget::class.java)) Store.setColor(this, id, c)
            for (id in widgetIds(MyWidget::class.java)) Store.setColor(this, id, c)
            for (id in libraryWidgetIds()) {
                Store.setColor(this, id, c)
                Store.setNum(this, "elem_bg_color_$id", c)
            }
            WidgetUpdater.render(this)
        }
    }

    private fun showColorDialog(
        title: String,
        initial: Int,
        onReset: (() -> Unit)? = null,
        onPick: (Int) -> Unit
    ) {
        var rgb = initial and 0xFFFFFF
        var alpha = Color.alpha(initial).let { if (it == 0) 255 else it }
        alpha = Math.round(Math.round(alpha * 20f / 255f) * 255f / 20f)

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(8))
        }

        val preview = View(this)
        fun repaint() {
            preview.setBackground(shape(
                Color.argb(alpha, Color.red(rgb), Color.green(rgb), Color.blue(rgb)),
                12
            ))
        }
        repaint()
        box.addView(preview, LinearLayout.LayoutParams(MATCH, dp(42)))

        box.addView(TextView(this).apply {
            text = "Выбери цвет и его оттенок"
            textSize = 13f
            setTextColor(INK)
            setPadding(dp(2), dp(12), 0, dp(5))
        })

        val picker = ColorPickerView(this).apply {
            selectedColor = initial
            contentDescription = "Палитра цветов: строки — цвета, слева светлые оттенки, справа тёмные"
        }
        picker.onPick = { color ->
            rgb = color and 0xFFFFFF
            picker.selectedColor = color
            repaint()
        }
        box.addView(
            picker,
            LinearLayout.LayoutParams(MATCH, dp(220)).apply {
                topMargin = dp(2)
            }
        )

        box.addView(TextView(this).apply {
            text = "Слева светлее · справа темнее"
            textSize = 11f
            setTextColor(SUB)
            setPadding(dp(2), dp(4), 0, 0)
        })

        val label = TextView(this).apply {
            setPadding(0, dp(12), 0, 0)
            text = "Непрозрачность: " + (Math.round(alpha * 20f / 255f) * 5) + "%"
            textSize = 12f
            setTextColor(SUB)
        }
        val seek = SeekBar(this).apply {
            max = 20
            progress = Math.round(alpha * 20f / 255f)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    alpha = Math.round(progress * 255f / 20f)
                    label.text = "Непрозрачность: " + (progress * 5) + "%"
                    repaint()
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        }
        box.addView(label)
        box.addView(seek)

        val builder = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton("Готово") { _, _ ->
                onPick(Color.argb(alpha, Color.red(rgb), Color.green(rgb), Color.blue(rgb)))
            }
            .setNegativeButton("Отмена", null)
        if (onReset != null) {
            builder.setNeutralButton("Сбросить цвет") { _, _ -> onReset() }
        }
        builder.show()
    }

    // ---------- Фото виджета ----------

    private fun appWallpaperFile(): File =
        File(File(filesDir, "theme").apply { mkdirs() }, "app_wallpaper.jpg")

    private fun loadAppWallpaper(): Bitmap? =
        appWallpaperFile().takeIf { it.isFile }?.let { SafeBitmap.decodeSampled(it, 2048) }

    private fun appWallpaperDialog() {
        AlertDialog.Builder(this)
            .setTitle("Обои приложения")
            .setItems(arrayOf("Выбрать изображение", "Убрать изображение")) { _, which ->
                if (which == 0) {
                    val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        type = "image/*"
                        addCategory(Intent.CATEGORY_OPENABLE)
                    }
                    startActivityForResult(intent, 4)
                } else {
                    appWallpaperFile().delete()
                    appWallpaperBitmap = null
                    wallpaperStyle = BackdropView.STYLE_SAMPLE
                    Store.setNum(this@MainActivity, "ui_wallpaper_style", wallpaperStyle)
                    applyTheme()
                    toast("Изображение убрано")
                }
            }
            .show()
    }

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
                    if (isLib(id)) Store.clearColor(this, id) else Store.setColor(this, id, defFor(id))
                    WidgetUpdater.render(this)
                }
            }
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_BACKUP_EXPORT || requestCode == REQUEST_BACKUP_IMPORT) {
            handleBackupResult(requestCode, resultCode, data)
            return
        }
        if (requestCode == 4) {
            if (resultCode != RESULT_OK || data?.data == null) return
            val uri = data.data!!
            Thread {
                try {
                    val bitmap = loadScaled(uri, 1600)
                        ?: throw IllegalStateException("Не удалось открыть выбранное изображение")
                    appWallpaperFile().outputStream().use {
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it)
                    }
                    runOnUiThread {
                        appWallpaperBitmap = bitmap
                        wallpaperStyle = BackdropView.STYLE_CUSTOM
                        Store.setNum(this, "ui_wallpaper_style", wallpaperStyle)
                        applyTheme()
                        toast("Изображение установлено")
                    }
                } catch (e: Exception) {
                    android.util.Log.w("MyWidgets", "Unable to set app wallpaper", e)
                    runOnUiThread { toast("Не удалось установить обои приложения") }
                }
            }.start()
            return
        }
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
                    if (!isLib(id)) Store.setColor(this, id, Store.colorOf(this, id, defFor(id)) and 0x00FFFFFF)
                    WidgetUpdater.render(this)
                }
            } catch (e: Exception) {
                android.util.Log.w("MyWidgets", "Unable to set widget photo", e)
            }
        }.start()
    }

    private fun loadScaled(u: Uri, maxSide: Int): Bitmap? {
        if (maxSide <= 0) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        } catch (_: Exception) {
            return null
        }
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0 || width > 100_000 || height > 100_000 ||
            width.toLong() * height.toLong() > 4_000_000_000L) return null

        val largestSide = max(width, height)
        var sampleSize = 1
        while (largestSide / sampleSize > maxSide && sampleSize <= (1 shl 29)) sampleSize *= 2
        var bmp: Bitmap? = null
        repeat(4) {
            if (bmp == null) {
                try {
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    bmp = contentResolver.openInputStream(u)?.use {
                        BitmapFactory.decodeStream(it, null, options)
                    }
                } catch (_: OutOfMemoryError) {
                    if (sampleSize > (1 shl 28)) return null
                    sampleSize *= 2
                } catch (_: Exception) {
                    return null
                }
            }
        }
        var decoded = bmp ?: return null

        val orient = try {
            contentResolver.openInputStream(u)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
            } ?: 1
        } catch (_: Exception) {
            1
        }
        val deg = when (orient) { 6 -> 90f; 3 -> 180f; 8 -> 270f; else -> 0f }
        val scale = maxSide.toFloat() / max(decoded.width, decoded.height)
        val matrix = Matrix()
        if (scale < 1f) matrix.postScale(scale, scale)
        if (deg != 0f) matrix.postRotate(deg)
        if (!matrix.isIdentity) {
            val transformed = try {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            } catch (_: OutOfMemoryError) {
                decoded.recycle()
                return null
            }
            if (transformed !== decoded) decoded.recycle()
            decoded = transformed
        }
        return decoded
    }

    // ---------- Приложения в папке ----------

    private fun appLabel(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) {
        pkg
    }

    private fun appsDialog(id: Int) {
        val sel = Store.apps(this, id).toMutableList()
        val preset = Store.preset(this, id)
        // Количество мест и отметка крупных значков берутся из реальной схемы.
        val providerName = AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider?.className.orEmpty()
        val isWideFolder = providerName == LibraryWidgetFolder24::class.java.name ||
            providerName == FolderWidget::class.java.name
        val folderW = if (isWideFolder) 240f else 180f
        val folderH = if (isWideFolder) 110f else 120f
        val slotRects = when {
            preset?.type == Library.T_FOLDER -> DrawFolder.layout(preset.variant, folderW, folderH)
            preset?.type == Library.T_APPS -> DrawExtra.appRects(180f, 120f) // старые экземпляры
            providerName == FolderWidget::class.java.name -> DrawFolder.layout(10, 240f, 110f)
            else -> DrawFolder.layout(10, 180f, 120f)
        }
        val maxApps = slotRects.size.coerceAtLeast(1)
        val isFolderWidget = preset?.type == Library.T_FOLDER ||
            providerName == FolderWidget::class.java.name ||
            providerName == LibraryWidgetFolder24::class.java.name
        val iconSizeKey = "folder_icon_size_$id"
        val largeSizeKey = "folder_icon_size_large_$id"
        val smallSizeKey = "folder_icon_size_small_$id"
        fun snapIconSize(value: Int): Int =
            (((value.coerceIn(60, 120) + 2) / 5) * 5).coerceIn(60, 120)

        // Existing folders keep their previous size: the old single value seeds
        // both new controls once, then large and small sizes can be tuned separately.
        val legacySize = snapIconSize(Store.num(this, iconSizeKey, 100))
        if (!Store.has(this, largeSizeKey)) Store.setNum(this, largeSizeKey, legacySize)
        if (!Store.has(this, smallSizeKey)) Store.setNum(this, smallSizeKey, legacySize)
        var largeIconSize = snapIconSize(Store.num(this, largeSizeKey, legacySize))
        var smallIconSize = snapIconSize(Store.num(this, smallSizeKey, legacySize))
        var allIconSize = snapIconSize((largeIconSize + smallIconSize + 1) / 2)
        Store.setNum(this, largeSizeKey, largeIconSize)
        Store.setNum(this, smallSizeKey, smallIconSize)
        fun isLargeSlot(index: Int): Boolean = DrawFolder.isLargeSlot(index, slotRects)
        val hasLargeSlots = slotRects.indices.any { isLargeSlot(it) }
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
            if (isFolderWidget) {
                val controls = if (hasLargeSlots) {
                    listOf("Все иконки" to allIconSize, "Большие иконки" to largeIconSize,
                        "Маленькие иконки" to smallIconSize)
                } else {
                    listOf("Все иконки" to allIconSize)
                }
                val labels = controls.map { (name, _) ->
                    TextView(this).apply { textSize = 13f }
                }
                val seeks = controls.map { (_, value) ->
                    SeekBar(this).apply {
                        max = 12
                        progress = (value - 60) / 5
                    }
                }

                fun refreshSizeControls() {
                    allIconSize = snapIconSize((largeIconSize + smallIconSize + 1) / 2)
                    Store.setNum(this@MainActivity, iconSizeKey, allIconSize)
                    val values = if (hasLargeSlots) {
                        listOf(allIconSize, largeIconSize, smallIconSize)
                    } else {
                        listOf(allIconSize)
                    }
                    for (index in values.indices) {
                        labels[index].text = "${controls[index].first}: ${values[index]}%"
                        seeks[index].progress = (values[index] - 60) / 5
                    }
                }

                for (index in seeks.indices) {
                    seeks[index].setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                            if (!fromUser) return
                            val value = (60 + progress * 5).coerceIn(60, 120)
                            when {
                                index == 0 -> {
                                    largeIconSize = value
                                    smallIconSize = value
                                }
                                controls[index].first == "Большие иконки" -> largeIconSize = value
                                else -> smallIconSize = value
                            }
                            Store.setNum(this@MainActivity, largeSizeKey, largeIconSize)
                            Store.setNum(this@MainActivity, smallSizeKey, smallIconSize)
                            refreshSizeControls()
                        }

                        override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                        override fun onStopTrackingTouch(seekBar: SeekBar?) {
                            WidgetUpdater.render(this@MainActivity)
                        }
                    })
                }

                refreshSizeControls()
                for (index in controls.indices) {
                    box.addView(labels[index])
                    box.addView(seeks[index])
                }
                if (hasLargeSlots) {
                    box.addView(TextView(this).apply {
                        text = "«Все иконки» задаёт один размер обеим группам. Два других ползунка меняют группы независимо."
                        textSize = 11f
                        setTextColor(SUB)
                        setPadding(0, 0, 0, dp(6))
                    })
                }
            }
            box.addView(TextView(this).apply {
                text = "Занято ${sel.size} из $maxApps. Порядок как в виджете."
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
                        text = appLabel(pkg) + if (isLargeSlot(i)) " · большое" else ""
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
            if (sel.size < maxApps) {
                box.addView(btn("+ Добавить приложения") { pickApps(sel, maxApps) { save(); redraw() } })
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

    private fun pickApps(sel: MutableList<String>, maxApps: Int, onDone: () -> Unit) {
        val pm = packageManager
        val room = maxApps - sel.size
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

    // ---------- Резервная копия ----------

    private fun createBackupPicker() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/zip"
            putExtra(Intent.EXTRA_TITLE, "MyWidgets-backup.zip")
        }
        startActivityForResult(intent, REQUEST_BACKUP_EXPORT)
    }

    private fun restoreBackupPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/zip"
        }
        startActivityForResult(intent, REQUEST_BACKUP_IMPORT)
    }

    private fun handleBackupResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val exporting = requestCode == REQUEST_BACKUP_EXPORT
        if (!exporting && requestCode != REQUEST_BACKUP_IMPORT) return

        backupProgressDialog?.dismiss()
        backupProgressDialog = AlertDialog.Builder(this)
            .setMessage(if (exporting) "Создаю резервную копию…" else "Проверяю и восстанавливаю резервную копию…")
            .setCancelable(false)
            .create()
            .also { it.show() }

        backupExecutor.execute {
            try {
                if (exporting) {
                    contentResolver.openOutputStream(uri)?.use { output -> writeBackup(output) }
                        ?: throw IllegalStateException("Не удалось открыть файл для записи")
                    runOnUiThread {
                        dismissBackupProgress()
                        if (!isFinishing && !isDestroyed) toast("Резервная копия создана")
                    }
                } else {
                    val restored = contentResolver.openInputStream(uri)?.use { input -> readBackup(input) }
                        ?: throw IllegalStateException("Не удалось открыть резервную копию")
                    runOnUiThread {
                        dismissBackupProgress()
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        WidgetUpdater.render(this)
                        val waiting = if (restored.pendingWidgets > 0) {
                            "; для ${restored.pendingWidgets} виджетов настройки применятся при добавлении на экран"
                        } else ""
                        toast("Восстановлено: ${restored.settings} настроек, ${restored.assets} файлов$waiting")
                        recreate()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("MyWidgets", "Backup operation failed", e)
                runOnUiThread {
                    dismissBackupProgress()
                    if (!isFinishing && !isDestroyed) {
                        toast(if (exporting) "Не удалось создать резервную копию" else
                            "Не удалось восстановить резервную копию. Проверь файл и повтори попытку")
                    }
                }
            }
        }
    }

    private fun dismissBackupProgress() {
        backupProgressDialog?.dismiss()
        backupProgressDialog = null
    }

    private data class BackupRestoreStats(
        val settings: Int, val assets: Int, val pendingWidgets: Int
    )

    /** Группы нужны, чтобы настройки старого ID привязывались к новому ID того же типа виджета. */
    private fun backupWidgetGroups(): LinkedHashMap<String, IntArray> {
        val manager = AppWidgetManager.getInstance(this)
        fun ids(cls: Class<*>): IntArray = manager.getAppWidgetIds(ComponentName(this, cls)).sortedArray()
        return linkedMapOf(
            "photo" to ids(MyWidget::class.java),
            "standalone_folder" to ids(FolderWidget::class.java),
            "library_square" to ids(LibraryWidget::class.java),
            "library_wide" to ids(LibraryWidgetWide::class.java),
            "library_large" to ids(LibraryWidgetLarge::class.java),
            "library_tall" to ids(LibraryWidgetTall::class.java),
            "library_folder24" to ids(LibraryWidgetFolder24::class.java)
        )
    }

    private fun writeBackup(output: java.io.OutputStream) {
        val prefs = getSharedPreferences("mw", MODE_PRIVATE).all
        val json = JSONObject()
        for ((key, value) in prefs) {
            val item = JSONObject()
            when (value) {
                is Boolean -> { item.put("type", "boolean"); item.put("value", value) }
                is Int -> { item.put("type", "int"); item.put("value", value) }
                is Long -> { item.put("type", "long"); item.put("value", value) }
                is Float -> { item.put("type", "float"); item.put("value", value.toDouble()) }
                is String -> { item.put("type", "string"); item.put("value", value) }
                is Set<*> -> {
                    item.put("type", "strings")
                    val values = JSONArray()
                    value.filterIsInstance<String>().forEach { values.put(it) }
                    item.put("value", values)
                }
                else -> continue
            }
            json.put(key, item)
        }

        val manifest = JSONObject().apply {
            put("formatVersion", 2)
            val widgets = JSONObject()
            backupWidgetGroups().forEach { (group, ids) ->
                val array = JSONArray()
                val pending = getSharedPreferences("mw", MODE_PRIVATE)
                    .getString("__restore_pending_$group", "").orEmpty()
                    .split(',').mapNotNull { it.trim().toIntOrNull() }
                (ids.toList() + pending).distinct().forEach { array.put(it) }
                widgets.put(group, array)
            }
            put("widgets", widgets)
        }

        ZipOutputStream(BufferedOutputStream(output)).use { zip ->
            zip.putNextEntry(ZipEntry("backup_manifest.json"))
            zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("preferences.json"))
            zip.write(json.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            for (folder in listOf("photos", "bg", "theme")) {
                val dir = File(filesDir, folder)
                dir.listFiles()?.filter { it.isFile }?.sortedBy { it.name }?.forEach { file ->
                    zip.putNextEntry(ZipEntry("$folder/${file.name}"))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        }
    }

    private data class BackupIdPlan(
        val mapping: Map<Int, Int>,
        val pending: Map<String, List<Int>>
    )

    /** Извлекает группы старых ID из нового и прежнего формата резервной копии. */
    private fun savedBackupWidgetGroups(
        manifest: JSONObject?, saved: JSONObject, entries: Map<String, File>
    ): LinkedHashMap<String, List<Int>> {
        val groups = linkedMapOf<String, MutableList<Int>>()
        val savedGroups = manifest?.optJSONObject("widgets")
        if (savedGroups != null) {
            for (group in listOf(
                "photo", "standalone_folder", "library_square", "library_wide",
                "library_large", "library_tall", "library_folder24"
            )) {
                val array = savedGroups.optJSONArray(group) ?: continue
                val ids = groups.getOrPut(group) { mutableListOf() }
                for (i in 0 until array.length()) {
                    val id = array.optInt(i, -1)
                    if (id >= 0 && id !in ids) ids.add(id)
                }
            }
        } else {
            // Старые архивы не содержали манифеста. Восстанавливаем группы
            // по сохранённым ключам и типу выбранного библиотечного виджета.
            val libraryIds = linkedSetOf<Int>()
            val standaloneFolderIds = linkedSetOf<Int>()
            val photoIds = linkedSetOf<Int>()
            val keys = saved.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                when {
                    key.startsWith("lt_") -> key.removePrefix("lt_").toIntOrNull()?.let { libraryIds.add(it) }
                    key.startsWith("apps_") -> key.removePrefix("apps_").toIntOrNull()?.let { standaloneFolderIds.add(it) }
                    key.startsWith("color_") -> key.removePrefix("color_").toIntOrNull()?.let { photoIds.add(it) }
                    key.startsWith("__restore_pending_") -> {
                        val group = key.removePrefix("__restore_pending_")
                        val value = saved.optJSONObject(key)?.optString("value").orEmpty()
                        val ids = value.split(',').mapNotNull { it.trim().toIntOrNull() }
                        if (group.isNotBlank() && ids.isNotEmpty()) {
                            groups.getOrPut(group) { mutableListOf() }.addAll(ids)
                        }
                    }
                }
            }
            standaloneFolderIds.removeAll(libraryIds)
            photoIds.removeAll(libraryIds)
            photoIds.removeAll(standaloneFolderIds)
            for (path in entries.keys) {
                if (!path.startsWith("bg/")) continue
                val oldId = path.substringAfter('/').substringBeforeLast('.').toIntOrNull() ?: continue
                if (oldId !in libraryIds && oldId !in standaloneFolderIds) photoIds.add(oldId)
            }
            if (photoIds.isNotEmpty()) groups.getOrPut("photo") { mutableListOf() }.addAll(photoIds)
            if (standaloneFolderIds.isNotEmpty()) groups.getOrPut("standalone_folder") { mutableListOf() }.addAll(standaloneFolderIds)

            val current = backupWidgetGroups()
            for (oldId in libraryIds) {
                val type = saved.optJSONObject("lt_$oldId")?.optInt("value", -1) ?: -1
                val variant = saved.optJSONObject("lv_$oldId")?.optInt("value", 0) ?: 0
                var group = when (Library.preferredProfile(type, variant)) {
                    "wide" -> "library_wide"
                    "tall" -> "library_tall"
                    "large" -> "library_large"
                    "folder42" -> "library_folder24"
                    else -> "library_square"
                }
                // Совместимость с экземплярами папки, созданными до профиля 4×2.
                if (group == "library_folder24" && current["library_folder24"]?.isEmpty() != false &&
                    current["library_wide"]?.isEmpty() == false) group = "library_wide"
                groups.getOrPut(group) { mutableListOf() }.add(oldId)
            }
        }
        return groups.mapValuesTo(linkedMapOf<String, List<Int>>()) { (_, ids) -> ids.distinct().sorted() }
    }

    /** Сначала сохраняет прежние ID без изменений, затем сопоставляет новые;
     * экземпляры, которых пока нет на рабочем столе, остаются в очереди. */
    private fun buildBackupIdPlan(
        manifest: JSONObject?, saved: JSONObject, entries: Map<String, File>
    ): BackupIdPlan {
        val currentGroups = backupWidgetGroups()
        val oldGroups = savedBackupWidgetGroups(manifest, saved, entries)
        val mapping = linkedMapOf<Int, Int>()
        val pending = linkedMapOf<String, List<Int>>()
        // Preserve IDs still used by a compatible provider. Legacy backups did not
        // store provider names; their old folder presets can now be inferred as 4×2
        // even though the live widget still belongs to another library-size provider.
        // Do not match across unrelated providers (for example, a reused photo ID).
        val allOldIds = oldGroups.values.flatten().distinct()
        val legacyLibraryCurrentIds = if (manifest == null) {
            currentGroups.filterKeys { it.startsWith("library_") }
                .values.flatMap { it.toList() }.toSet()
        } else emptySet()
        for (oldId in allOldIds) {
            val oldGroup = oldGroups.entries.firstOrNull { oldId in it.value }?.key ?: continue
            val compatibleIds = currentGroups[oldGroup]?.toList().orEmpty().toSet().toMutableSet()
            if (manifest == null && oldGroup == "library_folder24") {
                compatibleIds.addAll(legacyLibraryCurrentIds)
            }
            if (oldId in compatibleIds) mapping[oldId] = oldId
        }
        val claimedCurrent = mapping.values.toMutableSet()

        // Then pair removed IDs with newly created widgets of the same provider type.
        for ((group, oldIds) in oldGroups) {
            val available = currentGroups[group]?.toList().orEmpty().filterNot { it in claimedCurrent }.sorted()
            val unmatchedOld = oldIds.filterNot { it in mapping }
            for ((oldId, newId) in unmatchedOld.zip(available)) {
                mapping[oldId] = newId
                claimedCurrent.add(newId)
            }
            val waiting = oldIds.filterNot { it in mapping }
            if (waiting.isNotEmpty()) pending[group] = waiting
        }
        return BackupIdPlan(mapping, pending)
    }

    private fun remapBackupPreferenceKey(key: String, idMap: Map<Int, Int>): String {
        val simplePrefixes = listOf(
            "lt_", "lv_", "note_", "todo_", "done_", "tally_", "dd_", "dt_", "ds_",
            "color_", "apps_", "folder_icon_size_large_", "folder_icon_size_small_", "folder_icon_size_"
        )
        val prefix = simplePrefixes.firstOrNull { key.startsWith(it) }
        if (prefix != null) {
            val oldId = key.substring(prefix.length).toIntOrNull() ?: return key
            return prefix + (idMap[oldId] ?: oldId)
        }
        if (key.startsWith("elem_")) {
            val split = key.lastIndexOf('_')
            val oldId = key.substring(split + 1).toIntOrNull() ?: return key
            return key.substring(0, split + 1) + (idMap[oldId] ?: oldId)
        }
        return key
    }

    private fun restoreTransactionDir(): File = File(filesDir, ".restore_transaction")

    /**
     * A restore keeps the previous directories until the preferences commit is durable.
     * The transaction marker lets the next launch finish or roll back after process death.
     */
    private fun recoverInterruptedRestore(forceRollbackTransactionId: String? = null) {
        val root = restoreTransactionDir()
        if (!root.exists()) {
            getSharedPreferences("mw", MODE_PRIVATE).edit()
                .remove(RESTORE_TRANSACTION_KEY).commit()
            return
        }
        if (!File(root, "ready").isFile) {
            root.deleteRecursively()
            return
        }

        val preferences = getSharedPreferences("mw", MODE_PRIVATE)
        val committedId = preferences.getString(RESTORE_TRANSACTION_KEY, null)
        if (!committedId.isNullOrBlank() && committedId != forceRollbackTransactionId) {
            // The preference marker is committed atomically with restored settings.
            // Do not depend on transaction_id: cleanup may have removed that file already.
            if (root.deleteRecursively()) {
                preferences.edit().remove(RESTORE_TRANSACTION_KEY).commit()
            }
            return
        }

        val oldRoot = File(root, "old")
        for (folder in listOf("photos", "bg", "theme")) {
            val destination = File(filesDir, folder)
            val old = File(oldRoot, folder)
            val originallyExisted = File(root, "had_${folder}").exists()
            if (old.exists()) {
                destination.deleteRecursively()
                if (!old.renameTo(destination)) {
                    throw IllegalStateException("Не удалось вернуть прежнюю папку $folder")
                }
            } else if (!originallyExisted) {
                destination.deleteRecursively()
            }
            // If the old directory existed but was not moved yet, leave it untouched.
        }
        restoreOldPreferencesSnapshot(root)
        if (root.deleteRecursively()) {
            preferences.edit().remove(RESTORE_TRANSACTION_KEY).commit()
        }
    }

    private fun writeOldPreferencesSnapshot(root: File) {
        val json = JSONObject()
        for ((key, value) in getSharedPreferences("mw", MODE_PRIVATE).all) {
            val item = JSONObject()
            when (value) {
                is Boolean -> { item.put("type", "boolean"); item.put("value", value) }
                is Int -> { item.put("type", "int"); item.put("value", value) }
                is Long -> { item.put("type", "long"); item.put("value", value) }
                is Float -> { item.put("type", "float"); item.put("value", value.toDouble()) }
                is String -> { item.put("type", "string"); item.put("value", value) }
                is Set<*> -> {
                    item.put("type", "strings")
                    val values = JSONArray()
                    value.filterIsInstance<String>().forEach { values.put(it) }
                    item.put("value", values)
                }
                else -> continue
            }
            json.put(key, item)
        }
        val bytes = json.toString().toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_BACKUP_PREFS_BYTES) {
            throw IllegalStateException("Текущие настройки слишком велики для безопасного восстановления")
        }
        val file = File(root, "old_preferences.json")
        java.io.FileOutputStream(file).use { output ->
            output.write(bytes)
            output.fd.sync()
        }
    }

    private fun restoreOldPreferencesSnapshot(root: File) {
        val snapshot = File(root, "old_preferences.json")
        if (!snapshot.isFile) return // Compatibility with a transaction created by an older build.
        if (snapshot.length() > MAX_BACKUP_PREFS_BYTES) {
            throw IllegalStateException("Повреждён снимок прежних настроек")
        }
        val saved = try { JSONObject(snapshot.readText(Charsets.UTF_8)) }
            catch (_: Exception) { throw IllegalStateException("Не удалось прочитать прежние настройки") }
        val editor = getSharedPreferences("mw", MODE_PRIVATE).edit().clear()
        val keys = saved.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val item = saved.getJSONObject(key)
            when (item.getString("type")) {
                "boolean" -> editor.putBoolean(key, item.getBoolean("value"))
                "int" -> editor.putInt(key, item.getInt("value"))
                "long" -> editor.putLong(key, item.getLong("value"))
                "float" -> editor.putFloat(key, item.getDouble("value").toFloat())
                "string" -> editor.putString(key, item.getString("value"))
                "strings" -> {
                    val values = item.getJSONArray("value")
                    editor.putStringSet(key, (0 until values.length()).map { values.getString(it) }.toSet())
                }
                else -> throw IllegalStateException("Неизвестный тип в снимке прежних настроек")
            }
        }
        if (!editor.commit()) {
            throw IllegalStateException("Не удалось вернуть прежние настройки")
        }
    }

    private fun cleanupStaleUpdateApk() {
        File(File(cacheDir, "updates"), "update.apk").delete()
    }

    private fun isAllowedBackupPreferenceKey(key: String): Boolean {
        val exact = setOf(
            "idx", "lat", "lon", "city", "temp", "desc", "weather_updated_at",
            "wt", "wc", "wd", "wcity", "whi", "wlo", "whum", "wwind", "wfeels", "wht", "whc",
            "ui_color", "ui_wallpaper_color", "ui_wallpaper_style", "ui_color_mode",
            "ui_glass_on", "ui_glass", "ui_glass_transparency", "ui_ghost_transparency",
            "ui_glass_blur", "ui_glass_highlights", "ui_glass_reflections", "ui_glass_edge",
            "lt_pending", "lv_pending",
            "net_sample_at", "net_sample_rx", "net_sample_tx",
            "net_rate_down", "net_rate_up", "net_history_down"
        )
        if (key in exact) return true
        if (Regex("^(?:lt|lv|note|todo|done|tally|dd|dt|ds|color|apps|folder_icon_size|folder_icon_size_large|folder_icon_size_small)_\\d{1,10}$").matches(key)) return true
        if (Regex("^elem_(?:bg_color|text_color|icon_color|border_color|text_scale|bg_alpha|radius|border_width|shadow)_\\d{1,10}$").matches(key)) return true
        return Regex("^__restore_pending_(?:photo|standalone_folder|library_square|library_wide|library_large|library_tall|library_folder24)$").matches(key)
    }

    private fun validateBackupPreferences(saved: JSONObject) {
        if (saved.length() > 5000) throw IllegalArgumentException("В архиве слишком много настроек")
        val keys = saved.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key.length > 120 || !isAllowedBackupPreferenceKey(key)) {
                throw IllegalArgumentException("Недопустимый ключ настройки: $key")
            }
            val item = saved.optJSONObject(key)
                ?: throw IllegalArgumentException("Повреждена настройка: $key")
            val type = item.optString("type")
            val value = item.opt("value")
            when (type) {
                "boolean" -> if (value !is Boolean) throw IllegalArgumentException("Повреждена настройка: $key")
                "int" -> {
                    val number = value as? Number ?: throw IllegalArgumentException("Повреждена настройка: $key")
                    val d = number.toDouble()
                    if (!d.isFinite() || d % 1.0 != 0.0 || d < Int.MIN_VALUE || d > Int.MAX_VALUE) {
                        throw IllegalArgumentException("Недопустимое число в настройке: $key")
                    }
                    val intValue = d.toInt()
                    if (key == "ui_wallpaper_style" && intValue !in setOf(0, 1, 2, 4, 6, 7)) {
                        throw IllegalArgumentException("Недопустимый вариант фона: $key")
                    }
                    val validRange = when {
                        key == "ui_color_mode" -> -1..1
                        key in setOf("ui_glass_on", "ui_glass_highlights", "ui_glass_reflections", "ui_glass_edge") ||
                            key.startsWith("elem_shadow_") -> 0..1
                        key in setOf("ui_glass", "ui_glass_transparency", "ui_ghost_transparency") -> 0..100
                        key == "ui_glass_blur" -> 0..30
                        key == "whum" -> 0..100
                        key == "wwind" -> 0..1000
                        key.startsWith("folder_icon_size_") -> 60..120
                        key.startsWith("elem_bg_alpha_") -> 15..100
                        key.startsWith("elem_text_scale_") -> 75..135
                        key.startsWith("elem_radius_") -> 6..40
                        key.startsWith("elem_border_width_") -> 0..6
                        else -> null
                    }
                    if (validRange != null && intValue !in validRange) {
                        throw IllegalArgumentException("Значение настройки вне допустимого диапазона: $key")
                    }
                    if (key == "idx" && intValue < 0) {
                        throw IllegalArgumentException("Некорректный индекс фотографии в резервной копии")
                    }
                }
                "long" -> {
                    val number = value as? Number ?: throw IllegalArgumentException("Повреждена настройка: $key")
                    val longValue = number.toString().toLongOrNull()
                        ?: throw IllegalArgumentException("Недопустимое число в настройке: $key")
                    val validLong = when {
                        key == "net_sample_rx" || key == "net_sample_tx" -> longValue >= -1L
                        key == "weather_updated_at" || key.startsWith("net_") -> longValue >= 0L
                        key.startsWith("dd_") || key.startsWith("ds_") -> longValue in -365000L..365000L
                        else -> true
                    }
                    if (!validLong) throw IllegalArgumentException("Значение настройки вне допустимого диапазона: $key")
                }
                "float" -> {
                    val number = (value as? Number)?.toDouble()
                        ?: throw IllegalArgumentException("Повреждена настройка: $key")
                    if (!number.isFinite() || kotlin.math.abs(number) > 100_000_000.0) {
                        throw IllegalArgumentException("Недопустимое число в настройке: $key")
                    }
                }
                "string" -> {
                    val text = value as? String ?: throw IllegalArgumentException("Повреждена настройка: $key")
                    if (text.length > 16_384) throw IllegalArgumentException("Слишком длинное значение настройки: $key")
                    when (key) {
                        "lat" -> if (text.toDoubleOrNull()?.let { it.isFinite() && it in -90.0..90.0 } != true) {
                            throw IllegalArgumentException("Некорректная широта в резервной копии")
                        }
                        "lon" -> if (text.toDoubleOrNull()?.let { it.isFinite() && it in -180.0..180.0 } != true) {
                            throw IllegalArgumentException("Некорректная долгота в резервной копии")
                        }
                    }
                    if (key.startsWith("__restore_pending_")) {
                        val ids = text.split(',').filter { it.isNotBlank() }
                        if (ids.size > 512 || ids.any { it.toIntOrNull()?.let { id -> id >= 0 } != true }) {
                            throw IllegalArgumentException("Некорректный список виджетов в резервной копии")
                        }
                    }
                }
                "strings" -> {
                    val array = value as? JSONArray ?: throw IllegalArgumentException("Повреждена настройка: $key")
                    if (array.length() > 500) throw IllegalArgumentException("Слишком много значений настройки: $key")
                    for (i in 0 until array.length()) {
                        val entry = array.opt(i) as? String
                            ?: throw IllegalArgumentException("Повреждена настройка: $key")
                        if (entry.length > 1024) throw IllegalArgumentException("Слишком длинное значение настройки: $key")
                    }
                }
                else -> throw IllegalArgumentException("Неизвестный тип настройки: $key")
            }
        }
    }

    private fun validateBackupImage(file: File, relativeName: String) {
        val extension = relativeName.substringAfterLast('.', "").lowercase()
        if (extension !in setOf("jpg", "jpeg", "png", "webp")) {
            throw IllegalArgumentException("Неподдерживаемый формат изображения: $relativeName")
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val pixels = bounds.outWidth.toLong() * bounds.outHeight.toLong()
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0 ||
            bounds.outWidth > 12000 || bounds.outHeight > 12000 || pixels > 16_000_000L) {
            throw IllegalArgumentException("Некорректное или слишком большое изображение: $relativeName")
        }
        // Decode a small sample too: bounds-only parsing does not catch a truncated image body.
        var sampleSize = 1
        while (max(bounds.outWidth, bounds.outHeight) / sampleSize > 256) sampleSize *= 2
        val sample = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, sample)
            ?: throw IllegalArgumentException("Изображение повреждено: $relativeName")
        decoded.recycle()
    }

    private fun readBackup(input: java.io.InputStream): BackupRestoreStats {
        recoverInterruptedRestore()
        val transactionRoot = restoreTransactionDir()
        var preferencesCommitted = false
        if (transactionRoot.exists()) transactionRoot.deleteRecursively()
        val extractedRoot = File(transactionRoot, "extracted").apply { mkdirs() }
        val entries = LinkedHashMap<String, File>()
        var totalBytes = 0L
        var entryCount = 0

        try {
            ZipInputStream(BufferedInputStream(input)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_BACKUP_ENTRIES) {
                        throw IllegalArgumentException("В архиве слишком много записей")
                    }
                    if (entry.isDirectory) {
                        throw IllegalArgumentException("Архив содержит недопустимую папку: ${entry.name}")
                    }

                    val name = entry.name
                    val isPreferences = name == "preferences.json"
                    val isManifest = name == "backup_manifest.json"
                    val parts = name.split('/')
                    val isAsset = parts.size == 2 &&
                        parts[0] in listOf("photos", "bg", "theme") &&
                        parts[1].isNotBlank() && parts[1] != "." && parts[1] != ".." &&
                        !parts[1].startsWith(".") &&
                        parts[1].all { it.isLetterOrDigit() || it == '_' || it == '-' || it == '.' || it == ' ' } &&
                        parts[1].length <= 120 &&
                        parts[1].substringAfterLast('.', "").lowercase() in setOf("jpg", "jpeg", "png", "webp")
                    if (!isPreferences && !isManifest && !isAsset) {
                        throw IllegalArgumentException("В архиве есть недопустимый файл: $name")
                    }
                    if (entries.containsKey(name)) {
                        throw IllegalArgumentException("В архиве повторяется файл: $name")
                    }

                    val limit = when {
                        isPreferences -> MAX_BACKUP_PREFS_BYTES
                        isManifest -> MAX_BACKUP_MANIFEST_BYTES
                        else -> MAX_BACKUP_ASSET_BYTES
                    }
                    if (entry.size > limit) throw IllegalArgumentException("Файл в резервной копии слишком большой: $name")

                    val target = File(extractedRoot, name)
                    val canonicalRoot = extractedRoot.canonicalFile
                    if (!target.canonicalFile.path.startsWith(canonicalRoot.path + File.separator)) {
                        throw IllegalArgumentException("Недопустимый путь в архиве: $name")
                    }
                    target.parentFile?.mkdirs()
                    var entryBytes = 0L
                    val buffer = ByteArray(8192)
                    java.io.BufferedOutputStream(java.io.FileOutputStream(target)).use { out ->
                        while (true) {
                            val count = zip.read(buffer)
                            if (count < 0) break
                            entryBytes += count
                            totalBytes += count
                            if (entryBytes > limit || totalBytes > MAX_BACKUP_TOTAL_BYTES) {
                                throw IllegalArgumentException("Архив превышает допустимый размер")
                            }
                            out.write(buffer, 0, count)
                        }
                    }
                    entries[name] = target
                    zip.closeEntry()
                }
            }

            val prefsFile = entries["preferences.json"]
                ?: throw IllegalArgumentException("В архиве нет файла настроек")
            val saved = try { JSONObject(prefsFile.readText(Charsets.UTF_8)) }
                catch (_: Exception) { throw IllegalArgumentException("Файл настроек повреждён") }
            validateBackupPreferences(saved)

            val manifestFile = entries["backup_manifest.json"]
            val manifest = if (manifestFile != null) {
                val parsed = try { JSONObject(manifestFile.readText(Charsets.UTF_8)) }
                    catch (_: Exception) { throw IllegalArgumentException("Манифест резервной копии повреждён") }
                val format = parsed.optInt("formatVersion", -1)
                if (format !in 1..2 || parsed.optJSONObject("widgets") == null) {
                    throw IllegalArgumentException("Неизвестный формат резервной копии")
                }
                parsed
            } else null

            val assetEntries = entries.filterKeys { it.startsWith("photos/") || it.startsWith("bg/") || it.startsWith("theme/") }
            if (saved.length() == 0 && assetEntries.isEmpty()) {
                throw IllegalArgumentException("Резервная копия пустая: в ней нет настроек и файлов")
            }
            for ((name, file) in assetEntries) validateBackupImage(file, name)

            val idPlan = buildBackupIdPlan(manifest, saved, entries)
            val stagedRoot = File(transactionRoot, "staged")
            val oldRoot = File(transactionRoot, "old")
            stagedRoot.mkdirs()
            oldRoot.mkdirs()
            for (folder in listOf("photos", "bg", "theme")) File(stagedRoot, folder).mkdirs()

            val stagedNames = HashSet<String>()
            var assetCount = 0
            for ((path, source) in assetEntries) {
                val parts = path.split('/')
                var fileName = parts[1]
                if (parts[0] == "bg") {
                    val dot = fileName.lastIndexOf('.')
                    val base = if (dot > 0) fileName.substring(0, dot) else fileName
                    val extension = if (dot > 0) fileName.substring(dot) else ""
                    val oldId = base.toIntOrNull()
                    if (oldId != null) fileName = (idPlan.mapping[oldId] ?: oldId).toString() + extension
                }
                val relative = "${parts[0]}/$fileName"
                if (!stagedNames.add(relative)) {
                    throw IllegalArgumentException("После сопоставления ID совпали имена файлов: $relative")
                }
                val destination = File(File(stagedRoot, parts[0]), fileName)
                source.copyTo(destination, overwrite = false)
                assetCount++
            }

            val transactionId = java.util.UUID.randomUUID().toString()
            File(transactionRoot, "transaction_id").writeText(transactionId)
            for (folder in listOf("photos", "bg", "theme")) {
                val current = File(filesDir, folder)
                if (current.exists()) {
                    if (!current.isDirectory) throw IllegalStateException("Папка $folder повреждена")
                    File(transactionRoot, "had_$folder").createNewFile()
                }
            }
            // Persist an internal snapshot before marking the transaction ready.
            // It is used only when SharedPreferences.commit() reports a disk-write failure.
            writeOldPreferencesSnapshot(transactionRoot)
            java.io.FileOutputStream(File(transactionRoot, "ready")).use { marker ->
                marker.write('1'.code)
                marker.fd.sync()
            }

            for (folder in listOf("photos", "bg", "theme")) {
                val current = File(filesDir, folder)
                val old = File(oldRoot, folder)
                val staged = File(stagedRoot, folder)
                if (current.exists() && !current.renameTo(old)) {
                    throw IllegalStateException("Не удалось сохранить прежнюю папку $folder")
                }
                if (!staged.renameTo(current)) {
                    throw IllegalStateException("Не удалось установить новую папку $folder")
                }
            }

            val editor = getSharedPreferences("mw", MODE_PRIVATE).edit().clear()
            var settingsCount = 0
            val keys = saved.keys()
            while (keys.hasNext()) {
                val oldKey = keys.next()
                val key = remapBackupPreferenceKey(oldKey, idPlan.mapping)
                val item = saved.getJSONObject(oldKey)
                when (item.getString("type")) {
                    "boolean" -> editor.putBoolean(key, item.getBoolean("value"))
                    "int" -> editor.putInt(key, item.getInt("value"))
                    "long" -> editor.putLong(key, item.getLong("value"))
                    "float" -> editor.putFloat(key, item.getDouble("value").toFloat())
                    "string" -> editor.putString(key, item.getString("value"))
                    "strings" -> {
                        val array = item.getJSONArray("value")
                        val set = (0 until array.length()).map { array.getString(it) }.toSet()
                        editor.putStringSet(key, set)
                    }
                }
                settingsCount++
            }
            for (group in listOf(
                "photo", "standalone_folder", "library_square", "library_wide",
                "library_large", "library_tall", "library_folder24"
            )) {
                val waiting = idPlan.pending[group].orEmpty()
                val key = "__restore_pending_$group"
                if (waiting.isEmpty()) editor.remove(key)
                else editor.putString(key, waiting.joinToString(","))
            }
            editor.putString(RESTORE_TRANSACTION_KEY, transactionId)
            if (!editor.commit()) throw IllegalStateException("Android не сохранил восстановленные настройки")
            preferencesCommitted = true
            Store.normalizeSavedLocation(this)

            // The committed marker makes recovery finalize rather than roll back if cleanup is interrupted.
            if (transactionRoot.deleteRecursively()) {
                getSharedPreferences("mw", MODE_PRIVATE).edit().remove(RESTORE_TRANSACTION_KEY).commit()
            }
            return BackupRestoreStats(settingsCount, assetCount, idPlan.pending.values.sumOf { it.size })
        } catch (e: Exception) {
            try {
                recoverInterruptedRestore(
                    forceRollbackTransactionId = if (preferencesCommitted) null else
                        try { File(transactionRoot, "transaction_id").readText().trim() } catch (_: Exception) { null }
                )
            } catch (rollback: Exception) {
                throw IllegalStateException(
                    "Восстановление прервано, автоматический откат не завершился: ${rollback.message}",
                    e
                )
            }
            transactionRoot.deleteRecursively()
            throw e
        }
    }

    // ---------- Геолокация и погода ----------

    private fun requestLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            try {
                requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), 2)
            } catch (_: Exception) {
                say("Не удалось запросить разрешение. Проверь настройки приложения")
            }
        } else {
            getLocation()
        }
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(code, perms, res)
        if (code == 2 && res.isNotEmpty() && res[0] == PackageManager.PERMISSION_GRANTED) getLocation()
        else say("Без разрешения на геолокацию город не определить")
    }

    private fun cancelPendingLocationRequest() {
        locationRequestGeneration++
        locationCancellationSignal?.cancel()
        locationCancellationSignal = null
        val manager = pendingLocationManager
        val listener = pendingLocationListener
        if (manager != null && listener != null) {
            try {
                manager.removeUpdates(listener)
            } catch (_: Exception) {
            }
        }
        pendingLocationManager = null
        pendingLocationListener = null
    }

    private fun getLocation() {
        cancelPendingLocationRequest()
        val requestGeneration = locationRequestGeneration
        say("Определяю местоположение…")
        // Keep provider lookup off the UI thread; some devices can block here briefly.
        Thread {
            try {
                val lm = getSystemService(LOCATION_SERVICE) as LocationManager
                val enabled = lm.getProviders(true)
                val providers = listOf(
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.GPS_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER
                ).filter { enabled.contains(it) }

                var best: Location? = null
                for (provider in providers) {
                    try {
                        val location = lm.getLastKnownLocation(provider)
                        if (location != null && (best == null || location.time > best!!.time)) {
                            best = location
                        }
                    } catch (_: SecurityException) {
                    } catch (_: Exception) {
                    }
                }

                val known = best
                if (known != null) {
                    runOnUiThread {
                        if (requestGeneration == locationRequestGeneration && !isFinishing && !isDestroyed) {
                            onLocation(known)
                        }
                    }
                    return@Thread
                }

                val provider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER }
                runOnUiThread {
                    if (requestGeneration != locationRequestGeneration || isFinishing || isDestroyed) {
                        return@runOnUiThread
                    }
                    if (provider == null) {
                        say("Включи геолокацию в настройках телефона и попробуй снова")
                        return@runOnUiThread
                    }
                    try {
                        if (android.os.Build.VERSION.SDK_INT >= 30) {
                            val cancellation = CancellationSignal()
                            locationCancellationSignal = cancellation
                            lm.getCurrentLocation(provider, cancellation, mainExecutor) { location ->
                                if (requestGeneration == locationRequestGeneration &&
                                    locationCancellationSignal === cancellation &&
                                    !isFinishing && !isDestroyed) {
                                    locationCancellationSignal = null
                                    if (location != null) onLocation(location)
                                    else say("Не удалось получить местоположение. Проверь настройки геолокации")
                                }
                            }
                        } else {
                            // API 26-29 fallback; removeUpdates() runs when the Activity closes.
                            val listener = object : LocationListener {
                                override fun onLocationChanged(l: Location) {
                                    if (requestGeneration == locationRequestGeneration &&
                                        !isFinishing && !isDestroyed) onLocation(l)
                                }
                                override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
                                override fun onProviderEnabled(p: String) {}
                                override fun onProviderDisabled(p: String) {}
                            }
                            pendingLocationManager = lm
                            pendingLocationListener = listener
                            lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                        }
                    } catch (_: SecurityException) {
                        say("Нет разрешения на геолокацию")
                    } catch (e: Exception) {
                        android.util.Log.w("MyWidgets", "Location request failed", e)
                        say("Не удалось получить местоположение. Проверь настройки геолокации")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("MyWidgets", "Location provider lookup failed", e)
                runOnUiThread {
                    if (requestGeneration == locationRequestGeneration && !isFinishing && !isDestroyed) {
                        say("Не удалось получить местоположение. Проверь настройки геолокации")
                    }
                }
            }
        }.start()
    }

    private fun onLocation(l: Location) {
        cancelPendingLocationRequest()
        Store.saveLoc(this, l.latitude, l.longitude)
        say("Обновляю погоду…")
        Thread {
            try {
                WidgetUpdater.fetchWeather(this)
            } catch (e: Exception) {
                android.util.Log.w("MyWidgets", "Weather update failed", e)
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        say("Погода не загрузилась. Проверь подключение к интернету и попробуй снова")
                    }
                }
                return@Thread
            }
            WidgetUpdater.render(this)
            runOnUiThread {
                if (!isFinishing && !isDestroyed) refreshStatus()
            }
        }.start()
    }

    // ---------- Обновление приложения ----------

    private val RELEASE_PREFIX = "https://github.com/petyaclaude-wq/MyWidgets/releases/download/"

    /** Отпечатки сертификатов подписи пакета (SHA-256). */
    private fun signerHashes(pi: android.content.pm.PackageInfo?): Set<String> {
        if (pi == null) return emptySet()
        val sigs: Array<android.content.pm.Signature>? =
            if (android.os.Build.VERSION.SDK_INT >= 28) pi.signingInfo?.apkContentsSigners else pi.signatures
        if (sigs == null) return emptySet()
        return sigs.map { sg ->
            java.security.MessageDigest.getInstance("SHA-256").digest(sg.toByteArray())
                .joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    private fun sigFlag(): Int =
        if (android.os.Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
        else PackageManager.GET_SIGNATURES

    private fun checkUpdate() {
        say("Проверяю обновление…")
        val updateFile = File(File(cacheDir, "updates").apply { mkdirs() }, "update.apk")
        Thread {
            try {
                val j = JSONObject(
                    Net.get("https://api.github.com/repos/petyaclaude-wq/MyWidgets/releases/latest")
                )
                val tag = Regex("^(?:build-|v\\d+\\.\\d+\\.\\d+-build-)(\\d{1,6})$").matchEntire(j.getString("tag_name"))
                    ?: throw IllegalStateException("неожиданное имя версии")
                val remote = tag.groupValues[1].toInt()
                val installedInfo = packageManager.getPackageInfo(packageName, 0)
                val cur = if (android.os.Build.VERSION.SDK_INT >= 28) installedInfo.longVersionCode
                    else installedInfo.versionCode.toLong()
                if (remote <= cur) {
                    say("Стоит последняя версия (сборка $cur)")
                    return@Thread
                }
                val assets = j.getJSONArray("assets")
                var url: String? = null
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.getString("name") == "MyWidgets.apk") url = a.getString("browser_download_url")
                }
                if (url == null || !url.startsWith(RELEASE_PREFIX)) {
                    throw IllegalStateException("в релизе нет нужного файла")
                }
                say("Качаю сборку $remote…")
                Net.download(url, updateFile)

                // проверяем скачанный файл до установки: тот же пакет, новее, подписан нашим ключом
                val flags = sigFlag()
                val archive = packageManager.getPackageArchiveInfo(updateFile.path, flags)
                val installed = packageManager.getPackageInfo(packageName, flags)
                val ok = archive != null &&
                    archive.packageName == packageName &&
                    (if (android.os.Build.VERSION.SDK_INT >= 28) archive.longVersionCode else archive.versionCode.toLong()) > cur &&
                    signerHashes(archive).isNotEmpty() &&
                    signerHashes(archive) == signerHashes(installed)
                if (!ok) {
                    updateFile.delete()
                    say("Файл обновления не прошёл проверку подписи. Установка отменена.")
                    return@Thread
                }
                runOnUiThread { install(updateFile) }
            } catch (e: Exception) {
                updateFile.delete()
                android.util.Log.w("MyWidgets", "Update check failed", e)
                say("Не удалось проверить или загрузить обновление. Проверь подключение к интернету")
            }
        }.start()
    }

    private fun install(f: File) {
        try {
            if (!packageManager.canRequestPackageInstalls()) {
                pendingUpdateInstallFile = f
                say("Разреши установку из этого приложения и нажми «Обновить приложение» ещё раз")
                startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
                )
                return
            }
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", f)
            pendingUpdateInstallFile = f
            startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        } catch (e: Exception) {
            pendingUpdateInstallFile = null
            f.delete()
            android.util.Log.w("MyWidgets", "Unable to launch APK installer", e)
            say("Не удалось открыть установщик обновления")
        }
    }
}
