package com.petya.mywidgets

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Environment
import android.os.StatFs
import android.graphics.Paint
import android.graphics.RectF
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min

/** Five additional practical library widgets. */
object DrawExtra {
    fun draw(q: Q, type: Int, v: Int) {
        when (type) {
            Library.T_APPS -> apps(q, v)
            Library.T_STORAGE -> storage(q, v)
            Library.T_MEMORY -> memory(q, v)
            Library.T_CONNECTIVITY -> connectivity(q, v)
            Library.T_FOCUS -> focus(q, v)
        }
    }

    /** Two large app circles and eight compact circles, matching the supplied sketch. */
    fun appRects(w: Float, h: Float): List<RectF> {
        val m = min(w, h)
        val leftX = w * 0.18f
        val big = m * 0.34f
        val out = mutableListOf(
            RectF(leftX-big/2, h*0.25f-big/2, leftX+big/2, h*0.25f+big/2),
            RectF(leftX-big/2, h*0.75f-big/2, leftX+big/2, h*0.75f+big/2)
        )
        val small = m * 0.235f
        // Leave a clear gutter between the two large icons and the compact grid.
        val startX = w * 0.48f
        val stepX = w * 0.17f
        val startY = h * 0.20f
        val stepY = h * 0.30f
        val positions = listOf(
            0 to 0, 1 to 0, 2 to 0,
            0 to 1, 1 to 1, 2 to 1,
            0 to 2, 1 to 2
        )
        for ((col, row) in positions) {
            val x = startX + col * stepX
            val y = startY + row * stepY
            out.add(RectF(x-small/2, y-small/2, x+small/2, y+small/2))
        }
        return out
    }

    private fun apps(q: Q, v: Int) {
        val rects = appRects(q.w, q.h)
        val apps = if (q.id == 0) emptyList() else Store.apps(q.ctx, q.id)
        for ((i, r) in rects.withIndex()) {
            val pkg = apps.getOrNull(i)
            var done = false
            if (pkg != null) try {
                val d = SystemThemeColors.appIcon(q.ctx, pkg)
                    ?: throw IllegalStateException("Application icon is unavailable")
                d.setBounds(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt())
                d.draw(q.c); done = true
            } catch (_: Exception) { }
            if (!done) {
                val color = if (q.id == 0) intArrayOf(0xFF60A5FA.toInt(),0xFF34D399.toInt(),0xFFFBBF24.toInt(),0xFFF472B6.toInt())[i%4] else alphaOf(q.t.fg,0.12f)
                q.c.drawCircle(r.centerX(), r.centerY(), r.width()/2, fillP(color))
                q.c.drawCircle(r.centerX(), r.centerY(), r.width()/2, strokeP(alphaOf(q.t.fg,0.35f), q.m*0.012f))
            }
        }
        if (apps.isEmpty()) q.c.txt("Выбери приложения", q.cx, q.h*0.96f, textP(alphaOf(q.t.fg,0.65f), q.m*0.055f))
    }

    private fun storage(q: Q, v: Int) {
        val fs = StatFs(Environment.getDataDirectory().path)
        val total = fs.totalBytes.coerceAtLeast(1L)
        val free = fs.availableBytes.coerceAtLeast(0L)
        val used = (total-free).coerceAtLeast(0L)
        val f = (used.toFloat()/total).coerceIn(0f,1f)
        val gb = 1024.0*1024.0*1024.0
        val usedText = String.format(java.util.Locale.getDefault(), "%.1f ГБ", used/gb)
        val totalText = String.format(java.util.Locale.getDefault(), "из %.1f ГБ", total/gb)
        val title = "Хранилище"
        q.c.txt(title, q.cx, q.h*0.2f, textP(alphaOf(q.t.fg,0.72f),q.m*0.105f,2))
        q.c.txt(usedText, q.cx, q.h*0.48f, textP(q.t.fg,q.m*0.29f,2))
        val bw=q.w*0.78f; val bh=q.m*0.075f; val l=q.cx-bw/2; val y=q.h*0.68f
        q.c.rrect(l,y,l+bw,y+bh,bh/2,fillP(alphaOf(q.t.fg,0.15f)))
        q.c.rrect(l,y,l+bw*f,y+bh,bh/2,fillP(q.t.accent))
        q.c.txt(totalText,q.cx,q.h*0.86f,textP(alphaOf(q.t.fg,0.65f),q.m*0.09f))
    }

    private fun memory(q: Q, v: Int) {
        val am=q.ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info=ActivityManager.MemoryInfo(); am.getMemoryInfo(info)
        val total=info.totalMem.coerceAtLeast(1L); val avail=info.availMem.coerceAtLeast(0L)
        val used=(total-avail).coerceAtLeast(0L); val f=(used.toFloat()/total).coerceIn(0f,1f)
        val gb=1024.0*1024.0*1024.0
        q.c.txt("Оперативная память",q.cx,q.h*0.2f,textP(alphaOf(q.t.fg,0.72f),q.m*0.10f,2))
        q.c.txt(String.format(java.util.Locale.getDefault(),"%.1f ГБ",used/gb),q.cx,q.h*0.49f,textP(q.t.fg,q.m*0.3f,2))
        q.c.txt(String.format(java.util.Locale.getDefault(),"занято из %.1f ГБ",total/gb),q.cx,q.h*0.66f,textP(alphaOf(q.t.fg,0.65f),q.m*0.085f))
        val r=q.m*0.075f; ring(q.c,q.cx,q.h*0.84f,r,q.m*0.025f,f,q.t.accent,q.t.fg)
    }

    private fun connectivity(q: Q, v: Int) {
        val cm=q.ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps=cm.getNetworkCapabilities(cm.activeNetwork)
        val label=when {
            caps==null -> "Нет подключения"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Мобильная сеть"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Подключено"
        }
        val online=caps!=null
        val icon=if(online) "●" else "○"
        q.c.txt("Сеть",q.cx,q.h*0.22f,textP(alphaOf(q.t.fg,0.65f),q.m*0.11f,2))
        q.c.txt(icon,q.cx,q.h*0.52f,textP(if(online) q.t.accent else 0xFFEF4444.toInt(),q.m*0.38f,3))
        q.c.txt(label,q.cx,q.h*0.82f,textP(q.t.fg,q.m*0.13f,2))
    }

    private fun focus(q: Q, v: Int) {
        val cal=Calendar.getInstance()
        val mins=cal.get(Calendar.HOUR_OF_DAY)*60+cal.get(Calendar.MINUTE)
        val progress=mins/1440f
        val left=1440-mins
        q.c.txt("Сегодня",q.cx,q.h*0.2f,textP(alphaOf(q.t.fg,0.65f),q.m*0.11f,2))
        q.c.txt("${(progress*100).toInt()}%",q.cx,q.h*0.48f,textP(q.t.fg,q.m*0.34f,1))
        val bw=q.w*0.76f; val bh=q.m*0.075f; val l=q.cx-bw/2; val y=q.h*0.67f
        q.c.rrect(l,y,l+bw,y+bh,bh/2,fillP(alphaOf(q.t.fg,0.15f)))
        q.c.rrect(l,y,l+bw*progress,y+bh,bh/2,fillP(q.t.accent))
        q.c.txt("Осталось ${left/60} ч ${left%60} мин",q.cx,q.h*0.85f,textP(alphaOf(q.t.fg,0.7f),q.m*0.09f))
    }
}
