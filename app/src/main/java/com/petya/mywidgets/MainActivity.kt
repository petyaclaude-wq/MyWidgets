package com.petya.mywidgets

import android.Manifest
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
import android.graphics.drawable.RippleDrawable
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
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import kotlin.math.max

@Suppress("DEPRECATION", "MissingPermission")
class MainActivity : Activity() {

    private lateinit var statusView: TextView
    private lateinit var listBox: LinearLayout
    private lateinit var gridBox: LinearLayout
    private lateinit var bannerText: TextView
    private lateinit var bannerCancel: Button
    private lateinit var myScroll: ScrollView
    private lateinit var libScroll: ScrollView
    private val tabBtns = mutableListOf<Button>()
    private val chipBtns = mutableListOf<Button>()
    private var pendingBgId = 0
    private val shapeBtns = mutableListOf<Button>()
    private var libType = 0
    private var libShape = 0
    private var libTarget = 0

    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    private val BG = 0xFFFEFCE8.toInt()
    private val INK = 0xFF1F2937.toInt()
    private val SUB = 0xFF6B7280.toInt()
    private val TONE = 0xFFFEF08A.toInt()
    private val TONE2 = 0xFFFDE68A.toInt()
    private val GLASS = 0xB3FEFCE8.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val frame = FrameLayout(this)
        frame.addView(BackdropView(this), FrameLayout.LayoutParams(MATCH, MATCH))

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val content = FrameLayout(this)
        myScroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(buildMyTab()) }
        libScroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false; addView(buildLibTab()) }
        content.addView(myScroll)
        content.addView(libScroll)
        col.addView(content, LinearLayout.LayoutParams(MATCH, 0, 1f))

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = shape(GLASS, 30, TONE2)
            setPadding(dp(6), dp(6), dp(6), dp(6))
        }
        for ((i, name) in listOf("Мои виджеты", "Библиотека").withIndex()) {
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

        frame.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))
        setContentView(frame)
        selectTab(0)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        rebuildList()
    }

    // ---------- Стиль ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun shape(fill: Int, radiusDp: Int, stroke: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
            if (stroke != 0) setStroke(dp(1), stroke)
        }

    private fun styleBtn(b: Button, fill: Int, stroke: Int, radius: Int = 24) {
        b.background = RippleDrawable(ColorStateList.valueOf(0x22000000), shape(fill, radius, stroke), null)
        b.setTextColor(INK)
        b.isAllCaps = false
        b.stateListAnimator = null
    }

    private fun btn(t: String, a: () -> Unit) = Button(this).apply {
        text = t
        textSize = 14f
        styleBtn(this, TONE, TONE2)
        setOnClickListener { a() }
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = shape(GLASS, 20, TONE2)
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

    private fun refreshStatus() {
        val cur = packageManager.getPackageInfo(packageName, 0).versionCode
        val w = Store.weatherLine(this).ifEmpty { "ещё нет" }
        say("Сборка $cur · Погода: $w")
    }

    private fun widgetIds(cls: Class<*>): IntArray =
        AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this, cls))

    private fun defFor(id: Int): Int =
        if (widgetIds(MyWidget::class.java).contains(id)) Store.DEF_PHOTO else Store.DEF_FOLDER

    private fun selectTab(i: Int) {
        myScroll.visibility = if (i == 0) View.VISIBLE else View.GONE
        libScroll.visibility = if (i == 1) View.VISIBLE else View.GONE
        for ((k, b) in tabBtns.withIndex()) {
            if (k == i) styleBtn(b, TONE, TONE2, 22) else styleBtn(b, 0x00000000, 0, 22)
        }
    }

    // ---------- Вкладка «Мои виджеты» ----------

    private fun buildMyTab(): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(20))
        }
        box.addView(title("My Widgets"))
        statusView = TextView(this).apply {
            textSize = 13f
            setTextColor(SUB)
            setPadding(0, dp(4), 0, dp(16))
        }
        box.addView(statusView)

        val c = card()
        c.addView(btn("Цвет всех виджетов сразу") { allColorDialog() })
        c.addView(btn("Определить город и погоду") { requestLocation() }, lp(MATCH, WRAP, 8))
        c.addView(btn("Обновить приложение") { checkUpdate() }, lp(MATCH, WRAP, 8))
        box.addView(c)

        box.addView(TextView(this).apply {
            text = "Мои виджеты"
            textSize = 13f
            setTextColor(SUB)
            setPadding(dp(4), dp(20), 0, dp(6))
        })
        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(listBox)

        box.addView(TextView(this).apply {
            text = "Добавить виджет: долгий тап по рабочему столу → Виджеты → My Widgets. " +
                "Потом вернись сюда и настрой. Готовые стили ищи во вкладке «Библиотека»."
            textSize = 12f
            setTextColor(SUB)
            setPadding(dp(4), dp(14), dp(4), 0)
        })
        return box
    }

    private fun rebuildList() {
        listBox.removeAllViews()
        val folders = widgetIds(FolderWidget::class.java)
        val photos = widgetIds(MyWidget::class.java)
        val libs = widgetIds(LibraryWidget::class.java)
        if (folders.isEmpty() && photos.isEmpty() && libs.isEmpty()) {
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
                    "Папка #$id",
                    listOf<Pair<String, () -> Unit>>(
                        "Цвет" to { colorDialog(id) },
                        "Фото" to { bgDialog(id) },
                        "Приложения" to { appsDialog(id) }
                    )
                ),
                lp(MATCH, WRAP, 10)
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
                ),
                lp(MATCH, WRAP, 10)
            )
        }
        for (id in libs) {
            val pr = Store.preset(this, id)
            val type = pr?.type ?: 0
            val acts = mutableListOf<Pair<String, () -> Unit>>(
                "Сменить стиль" to {
                    libTarget = id
                    libType = type
                    libShape = pr?.shape ?: 0
                    styleChips()
                    updateBanner()
                    rebuildGrid()
                    selectTab(1)
                }
            )
            when (type) {
                Library.T_DAYS -> acts.add("Настроить" to { dayDialog(id) })
                Library.T_NOTE -> acts.add("Настроить" to { noteDialog(id) })
                Library.T_TODO -> acts.add("Настроить" to { todoDialog(id) })
                Library.T_TALLY -> acts.add("Сбросить" to {
                    Store.setNum(this, "tally_$id", 0)
                    WidgetUpdater.render(this)
                })
            }
            listBox.addView(row("${Library.types[type]} #$id", acts), lp(MATCH, WRAP, 10))
        }
    }

    private fun row(title: String, acts: List<Pair<String, () -> Unit>>): LinearLayout {
        val c = card()
        c.addView(TextView(this).apply { text = title; textSize = 15f; setTextColor(INK) })
        val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((i, pr) in acts.withIndex()) {
            val b = Button(this).apply {
                text = pr.first
                textSize = 12f
                styleBtn(this, TONE, TONE2, 20)
                setOnClickListener { pr.second() }
            }
            line.addView(b, LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                if (i > 0) leftMargin = dp(6)
            })
        }
        c.addView(line, lp(MATCH, WRAP, 10))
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
        box.addView(title("Библиотека"))
        val total = Library.types.size * Shapes.names.size * Library.palettes.size
        box.addView(TextView(this).apply {
            text = "$total стилей: ${Library.types.size} типов × ${Shapes.names.size} форм × " +
                "${Library.palettes.size} цветов"
            textSize = 13f
            setTextColor(SUB)
            setPadding(0, dp(4), 0, dp(6))
        })

        box.addView(label("Тип виджета"))
        box.addView(chipRow(Library.types, chipBtns) { libType = it; styleChips(); rebuildGrid() })
        box.addView(label("Форма"))
        box.addView(chipRow(Shapes.names, shapeBtns) { libShape = it; styleChips(); rebuildGrid() })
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

        box.addView(label("Цвет"))
        gridBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        box.addView(gridBox)
        updateBanner()
        rebuildGrid()
        return box
    }

    private fun styleChips() {
        for ((i, b) in chipBtns.withIndex()) {
            if (i == libType) styleBtn(b, TONE, TONE2, 19) else styleBtn(b, 0x00000000, TONE2, 19)
        }
        for ((i, b) in shapeBtns.withIndex()) {
            if (i == libShape) styleBtn(b, TONE, TONE2, 19) else styleBtn(b, 0x00000000, TONE2, 19)
        }
    }

    private fun updateBanner() {
        if (libTarget == 0) {
            bannerText.text = "Выбери тип, форму и цвет. Нажми на плитку, и виджет появится на рабочем столе " +
                "(лаунчер попросит подтвердить)."
            bannerCancel.visibility = View.GONE
        } else {
            bannerText.text = "Стиль для виджета #$libTarget: выбери тип, форму и нажми на плитку цвета."
            bannerCancel.visibility = View.VISIBLE
        }
    }

    private fun rebuildGrid() {
        gridBox.removeAllViews()
        val pals = Library.palettes
        val gap = dp(8)
        val tw = (resources.displayMetrics.widthPixels - dp(40) - gap * 2) / 3
        val th = (tw * 0.85f).toInt()
        var i = 0
        while (i < pals.size) {
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (k in 0 until 3) {
                val idx = i + k
                val v: View = if (idx < pals.size) tile(libType, idx) else View(this)
                line.addView(v, LinearLayout.LayoutParams(tw, th).apply { if (k < 2) rightMargin = gap })
            }
            gridBox.addView(line, lp(MATCH, WRAP).apply { bottomMargin = gap })
            i += 3
        }
    }

    private fun sample(type: Int): Pair<String, String> = when (type) {
        0 -> "12:30" to "ср, 2 дек"
        1 -> "+5°" to "Город · ясно"
        2 -> Calendar.getInstance().get(Calendar.DAY_OF_MONTH).toString() to "среда"
        3 -> "12:30" to "+5° ясно"
        Library.T_CALENDAR -> "Декабрь" to "Пн Вт Ср"
        Library.T_BATTERY -> "78%" to "заряд"
        Library.T_STORAGE -> "42 ГБ" to "свободно"
        Library.T_DAY -> "64%" to "дня прошло"
        Library.T_YEAR -> "93%" to "2026 год"
        Library.T_MOON -> "Луна" to "фаза"
        Library.T_WEEK -> "Пн Вт Ср" to "неделя"
        Library.T_QUOTE -> "Цитата" to "дня"
        Library.T_NEWYEAR -> "22" to "до Нового года"
        Library.T_DAYS -> "120" to "дней до"
        Library.T_NOTE -> "Заметка" to "свой текст"
        Library.T_TALLY -> "7" to "тап +1"
        Library.T_TODO -> "☐ Дело" to "☑ Готово"
        else -> "10:10" to "стрелки"
    }

    private fun tile(type: Int, idx: Int): View {
        val pal = Library.palettes[idx]
        val f = FrameLayout(this).apply { setOnClickListener { onPreset(type, idx) } }
        f.addView(ShapeTile(this, libShape, pal.bg), FrameLayout.LayoutParams(MATCH, MATCH))
        val (big, small) = sample(type)
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        inner.addView(TextView(this).apply {
            text = big
            textSize = 18f
            setTextColor(pal.fg)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        })
        inner.addView(TextView(this).apply {
            text = small
            textSize = 9f
            setTextColor(pal.fg)
        })
        f.addView(inner, FrameLayout.LayoutParams(MATCH, MATCH))
        return f
    }

    private fun onPreset(type: Int, pal: Int) {
        if (libTarget != 0) {
            Store.setPreset(this, libTarget, type, pal, libShape)
            WidgetUpdater.render(this)
            libTarget = 0
            updateBanner()
            toast("Стиль применён")
            selectTab(0)
            rebuildList()
            return
        }
        Store.setPending(this, type, pal, libShape)
        val mgr = AppWidgetManager.getInstance(this)
        if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(this, LibraryWidget::class.java), null, null)
        } else {
            toast("Лаунчер не умеет сам. Добавь виджет «Из библиотеки» вручную, стиль подхватится")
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

    private fun todoDialog(id: Int) {
        val ctx = this
        val items = Store.todoItems(ctx, id)
        val box = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val ets = (0 until 4).map { i ->
            EditText(ctx).apply {
                hint = "Пункт ${i + 1}"
                setSingleLine()
                setText(items[i])
            }.also { box.addView(it) }
        }
        AlertDialog.Builder(ctx)
            .setTitle("Список дел (до 4 пунктов)")
            .setView(padded(box))
            .setPositiveButton("Сохранить") { _, _ ->
                Store.setStr(ctx, "todo_$id", ets.joinToString("\u0001") { it.text.toString().trim() })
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
                    WidgetUpdater.render(ctx)
                }, d.year, d.monthValue - 1, d.dayOfMonth).show()
            }
            .setNegativeButton("Отмена", null)
            .show()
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
