package com.petya.mywidgets

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.LinearGradient
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Environment
import android.os.StatFs
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Самостоятельные макеты второй половины библиотеки.
 * Здесь нет повторного вызова старого макета с декоративной рамкой: каждый номер
 * выбирает другую композицию и показывает те же актуальные данные в новом виде.
 */
object DrawExtended {
    fun draw(q: Q, type: Int, variant: Int) {
        when (type) {
            Library.T_BATTERY -> battery(q, variant - 10)
            Library.T_CLOCK -> clock(q, variant - 10)
            Library.T_ANALOG -> analog(q, variant - 10)
            Library.T_WEATHER -> weather(q, variant - 10)
            Library.T_CALENDAR -> calendar(q, variant - 10)
            Library.T_PHOTO -> photo(q, variant - 10)
            Library.T_NOTE -> note(q, variant - 10)
            Library.T_DAYS -> days(q, variant - 10)
            Library.T_STORAGE -> metric(q, 0, variant)
            Library.T_MEMORY -> metric(q, 1, variant)
            Library.T_CONNECTIVITY -> metric(q, 2, variant)
            Library.T_FOCUS -> metric(q, 3, variant)
            else -> q.c.txt("Виджет", q.cx, q.cy, textP(q.t.fg, q.m * .14f, 2))
        }
    }

    private fun title(q: Q, s: String, y: Float = q.h * .13f, size: Float = .085f) {
        q.c.txt(s, q.cx, y, textP(alphaOf(q.t.fg, .68f), q.m * size, 2))
    }

    private fun progress(q: Q, x: Float, y: Float, w: Float, f: Float, thick: Float = .055f, color: Int = q.t.accent) {
        val h = q.m * thick
        q.c.rrect(x, y, x + w, y + h, h / 2f, fillP(alphaOf(q.t.fg, .14f)))
        q.c.rrect(x, y, x + max(h, w * f.coerceIn(0f, 1f)), y + h, h / 2f, fillP(color))
    }

    private fun battery(q: Q, k: Int) {
        val (pct, charging) = Data.battery(q.ctx)
        val f = pct / 100f
        val col = if (pct <= 20 && !charging) 0xFFEF4444.toInt() else q.t.accent
        val c = q.c; val m = q.m; val fg = q.t.fg
        val status = if (charging) "ЗАРЯЖАЕТСЯ" else "УРОВЕНЬ ЗАРЯДА"
        when (k) {
            0 -> { // Вертикальная карточка: шкала слева, значение справа
                c.rrect(q.w*.12f,q.h*.16f,q.w*.36f,q.h*.84f,m*.10f,fillP(alphaOf(fg,.10f)))
                c.rrect(q.w*.17f,q.h*(.80f-.58f*f),q.w*.31f,q.h*.80f,m*.06f,fillP(col))
                c.txt("$pct%",q.w*.67f,q.h*.43f,textP(fg,m*.31f,1))
                c.txt(if(charging) "⚡" else "БАТАРЕЯ",q.w*.67f,q.h*.66f,textP(col,m*.085f,2))
            }
            1 -> { // Две крупные цифры в отдельных блоках и текстовый статус
                val s=pct.toString().padStart(2,'0')
                val boxW=q.w*.34f; val boxH=q.h*.48f; val gap=m*.035f
                for(i in s.indices){val x=q.cx+(i-.5f)*(boxW+gap); c.rrect(x-boxW/2,q.h*.20f,x+boxW/2,q.h*.20f+boxH,m*.07f,fillP(alphaOf(col,.18f))); c.txt("${s[i]}",x,q.h*.44f,textP(fg,m*.34f,3))}
                c.txt("%  ·  $status",q.cx,q.h*.82f,textP(alphaOf(fg,.68f),m*.075f,2))
            }
            2 -> { // Кольцо с числом и две информационные плашки
                ring(c,q.cx,q.h*.43f,m*.29f,m*.055f,f,col,fg)
                c.txt("$pct%",q.cx,q.h*.43f,textP(fg,m*.22f,2))
                c.rrect(q.w*.12f,q.h*.79f,q.w*.48f,q.h*.91f,m*.05f,fillP(alphaOf(col,.18f)))
                c.rrect(q.w*.52f,q.h*.79f,q.w*.88f,q.h*.91f,m*.05f,fillP(alphaOf(fg,.08f)))
                c.txt(if(charging)"Зарядка" else "Разряд",q.w*.30f,q.h*.85f,textP(fg,m*.07f,2))
                c.txt(if(pct<=20)"Низкий" else "Норма",q.w*.70f,q.h*.85f,textP(fg,m*.07f,2))
            }
            3 -> { // Многоступенчатый индикатор из пяти сегментов
                title(q,"АККУМУЛЯТОР",q.h*.18f)
                val gap=q.w*.025f; val x0=q.w*.10f; val bw=(q.w*.80f-gap*4)/5f; val y=q.h*.38f
                for(i in 0..4){val left=x0+i*(bw+gap); c.rrect(left,y,left+bw,y+m*.23f,m*.04f,fillP(if(pct>=i*20+10) col else alphaOf(fg,.12f)))}
                c.txt("$pct%",q.cx,q.h*.76f,textP(fg,m*.24f,2)); c.txt(if(charging)"Идёт зарядка" else "Остаток энергии",q.cx,q.h*.89f,textP(alphaOf(fg,.65f),m*.075f))
            }
            4 -> { // Боковой разрез: крупный процент и вертикальная шкала
                // Процент — единый текстовый блок: отдельные «число» и «%» пересекались
                // при трёхзначном значении и на узких tall-профилях.
                c.txt("$pct%",q.w*.38f,q.h*.47f,textP(fg,m*.28f,1),q.w*.58f)
                val x=q.w*.83f; val top=q.h*.20f; val bottom=q.h*.78f
                c.rrect(x-m*.055f,top,x+m*.055f,bottom,m*.05f,strokeP(alphaOf(fg,.4f),m*.018f))
                c.rrect(x-m*.035f,bottom-(bottom-top-.04f*m)*f,x+m*.035f,bottom-.02f*m,m*.03f,fillP(col))
                c.txt(if(charging)"⚡" else "ЗАРЯД",q.cx,q.h*.86f,textP(alphaOf(fg,.65f),m*.075f,2))
            }
            5 -> { // Полукруглый прибор с отдельным указателем
                val r=m*.37f; val cy=q.h*.62f; val rect=RectF(q.cx-r,cy-r,q.cx+r,cy+r)
                c.drawArc(rect,180f,180f,false,strokeP(alphaOf(fg,.14f),m*.085f))
                c.drawArc(rect,180f,180f*f,false,strokeP(col,m*.085f))
                val p=pol(q.cx,cy,r*.78f,180f+180f*f); c.drawCircle(p.x,p.y,m*.025f,fillP(col))
                c.txt("$pct%",q.cx,q.h*.39f,textP(fg,m*.24f,2)); c.txt(if(charging)"ПИТАНИЕ ПОДКЛЮЧЕНО" else "УРОВЕНЬ",q.cx,q.h*.90f,textP(alphaOf(fg,.65f),m*.067f,2))
            }
            6 -> { // Матрица из 20 лампочек, разбитая на две строки
                c.txt("$pct%",q.cx,q.h*.30f,textP(fg,m*.34f,1)); val cols=10; val gap=q.w*.035f; val sw=(q.w*.82f-gap*(cols-1))/cols; val x0=q.w*.09f
                for(i in 0 until 20){val x=x0+(i%cols)*(sw+gap);val y=q.h*.53f+(i/cols)*m*.16f;c.drawCircle(x+sw/2,y,sw*.34f,fillP(if(i<pct/5)col else alphaOf(fg,.15f)))}
                c.txt(if(charging)"Зарядка" else "Остаток",q.cx,q.h*.87f,textP(alphaOf(fg,.68f),m*.08f))
            }
            7 -> { // Компактная панель с крупным молниевым знаком
                c.rrect(q.w*.08f,q.h*.14f,q.w*.92f,q.h*.86f,m*.11f,fillP(alphaOf(col,.13f)))
                c.txt(if(charging)"⚡" else "▰",q.w*.29f,q.cy,textP(col,m*.33f,3)); c.txt("$pct%",q.w*.66f,q.h*.47f,textP(fg,m*.26f,2)); c.txt(status,q.w*.66f,q.h*.68f,textP(alphaOf(fg,.68f),m*.062f,2))
                progress(q,q.w*.17f,q.h*.78f,q.w*.66f,f,.035f,col)
            }
            8 -> { // Шкала-полоска с отметками и числом над ней
                c.txt("$pct%",q.cx,q.h*.32f,textP(fg,m*.34f,1)); val x=q.w*.12f; val y=q.h*.58f; val w=q.w*.76f
                progress(q,x,y,w,f,.11f,col)
                for(i in 0..4){val xx=x+w*i/4f;c.drawLine(xx,y-m*.07f,xx,y+m*.20f,strokeP(alphaOf(fg,.55f),m*.009f))}
                c.txt("0",x,y+m*.30f,textP(alphaOf(fg,.55f),m*.07f,0,Paint.Align.LEFT));c.txt("100",x+w,y+m*.30f,textP(alphaOf(fg,.55f),m*.07f,0,Paint.Align.RIGHT))
            }
            else -> { // Капля энергии с уровнем внутри
                val path=Path(); path.moveTo(q.cx,q.h*.16f);path.cubicTo(q.w*.17f,q.h*.55f,q.w*.20f,q.h*.83f,q.cx,q.h*.83f);path.cubicTo(q.w*.80f,q.h*.83f,q.w*.83f,q.h*.55f,q.cx,q.h*.16f);path.close()
                c.drawPath(path,strokeP(alphaOf(fg,.4f),m*.018f)); c.drawPath(path,fillP(alphaOf(col,.12f)))
                c.txt("$pct%",q.cx,q.h*.53f,textP(fg,m*.24f,2)); c.txt(if(charging)"Заряжается" else "Энергия",q.cx,q.h*.70f,textP(col,m*.078f,2))
            }
        }
    }

    private fun clock(q: Q, k: Int) {
        val cal=Calendar.getInstance(); val hh=two(cal.get(Calendar.HOUR_OF_DAY)); val mm=two(cal.get(Calendar.MINUTE)); val ss=two(cal.get(Calendar.SECOND)); val day=cal.get(Calendar.DAY_OF_MONTH); val month=MONTHS_GEN[cal.get(Calendar.MONTH)]; val dow=DAYS_FULL[dowMon(cal)]
        val c=q.c; val m=q.m; val fg=q.t.fg; val a=q.t.accent
        val time="$hh:$mm"
        when(k){
            0->{ // Дата как вертикальная метка, время занимает правую часть
                c.rrect(q.w*.09f,q.h*.18f,q.w*.34f,q.h*.82f,m*.08f,fillP(a));c.txt("$day",q.w*.215f,q.h*.45f,textP(0xFFFFFFFF.toInt(),m*.27f,2));c.txt(month.take(3).uppercase(),q.w*.215f,q.h*.65f,textP(0xFFFFFFFF.toInt(),m*.065f,2));c.txt(time,q.w*.64f,q.h*.43f,textP(fg,m*.27f,1));c.txt(dow,q.w*.64f,q.h*.68f,textP(alphaOf(fg,.68f),m*.075f))
            }
            1->{ // Циферблат с цифровым временем в отдельной нижней плашке
                dial(q, q.cx,q.h*.43f,m*.27f, cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE),0)
                c.rrect(q.w*.20f,q.h*.77f,q.w*.80f,q.h*.91f,m*.05f,fillP(alphaOf(a,.18f)));c.txt(time,q.cx,q.h*.84f,textP(fg,m*.13f,2))
            }
            2->{ // Четыре цифровые плитки, дата в верхней строке
                title(q,"$dow, $day $month",q.h*.17f,.070f);val digits="$hh$mm";val bw=q.w*.18f;val gap=q.w*.025f;val x0=q.cx-(bw*4+gap*3)/2
                for(i in 0..3){val x=x0+i*(bw+gap);c.rrect(x,q.h*.32f,x+bw,q.h*.70f,m*.045f,fillP(if(i==2)alphaOf(a,.32f) else alphaOf(fg,.10f)));c.txt("${digits[i]}",x+bw/2,q.h*.51f,textP(fg,m*.22f,2))}
                c.txt("${if(cal.get(Calendar.HOUR_OF_DAY)<12)"ДО ПОЛУДНЯ" else "ПОСЛЕ ПОЛУДНЯ"}",q.cx,q.h*.84f,textP(a,m*.07f,2))
            }
            3->{ // Горизонтальная лента: часы слева, минуты справа
                c.txt(hh,q.w*.27f,q.h*.52f,textP(fg,m*.48f,1));c.txt(":",q.cx,q.h*.50f,textP(a,m*.27f,2));c.txt(mm,q.w*.73f,q.h*.52f,textP(fg,m*.48f,1));c.drawLine(q.w*.12f,q.h*.76f,q.w*.88f,q.h*.76f,strokeP(alphaOf(fg,.18f),m*.012f));c.txt("$day $month",q.cx,q.h*.86f,textP(alphaOf(fg,.65f),m*.075f))
            }
            4->{ // Время по центру, слева вертикальный календарь
                c.drawLine(q.w*.25f,q.h*.16f,q.w*.25f,q.h*.84f,strokeP(alphaOf(a,.55f),m*.018f));c.txt("${DAYS_SHORT[dowMon(cal)]}",q.w*.25f,q.h*.30f,textP(a,m*.09f,2));c.txt("$day",q.w*.25f,q.h*.52f,textP(fg,m*.21f,2));c.txt(month.take(3),q.w*.25f,q.h*.69f,textP(alphaOf(fg,.65f),m*.065f));c.txt(time,q.w*.64f,q.h*.52f,textP(fg,m*.24f,1));c.txt("$ss сек",q.w*.64f,q.h*.70f,textP(alphaOf(fg,.55f),m*.065f))
            }
            5->{ // Четыре карточки: дата, час, минуты, секунды
                val vals=listOf(day.toString().padStart(2,'0'),hh,mm,ss);val labs=listOf("ДЕНЬ","ЧАС","МИН","СЕК");val gap=q.w*.025f;val bw=(q.w*.84f-gap*3)/4f
                for(i in 0..3){val x=q.w*.08f+i*(bw+gap);c.rrect(x,q.h*.24f,x+bw,q.h*.77f,m*.055f,fillP(alphaOf(if(i==2)a else fg,.13f)));c.txt(vals[i],x+bw/2,q.h*.48f,textP(fg,m*.19f,2));c.txt(labs[i],x+bw/2,q.h*.66f,textP(alphaOf(fg,.62f),m*.055f,2))}
                c.txt(month.uppercase(),q.cx,q.h*.88f,textP(a,m*.07f,2))
            }
            6->{ // Большое время и тонкая шкала суток
                c.txt(time,q.cx,q.h*.42f,textP(fg,min(q.w*.25f,q.h*.34f),1));val f=(cal.get(Calendar.HOUR_OF_DAY)*60+cal.get(Calendar.MINUTE))/1440f;progress(q,q.w*.13f,q.h*.67f,q.w*.74f,f,.045f,a);c.txt("${(f*100).toInt()}% дня · $dow",q.cx,q.h*.83f,textP(alphaOf(fg,.65f),m*.07f))
            }
            7->{ // Циферблат по диагонали и блок с датой
                dial(q,q.w*.36f,q.h*.48f,m*.28f,cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE),2)
                c.txt(time,q.w*.72f,q.h*.43f,textP(fg,m*.16f,2));c.txt("$day",q.w*.72f,q.h*.63f,textP(a,m*.17f,1));c.txt(month,q.w*.72f,q.h*.77f,textP(alphaOf(fg,.68f),m*.06f))
            }
            8->{ // Тонкая типографская композиция с вертикальными разделителями
                c.txt(dow.uppercase(),q.cx,q.h*.22f,textP(a,m*.075f,2));c.txt(time,q.cx,q.h*.51f,textP(fg,m*.35f,1));c.drawLine(q.w*.15f,q.h*.69f,q.w*.85f,q.h*.69f,strokeP(alphaOf(fg,.22f),m*.008f));c.txt("$day $month",q.cx,q.h*.82f,textP(alphaOf(fg,.72f),m*.085f))
            }
            else->{ // Три кольца даты/часов/минут
                ring(c,q.cx,q.cy,m*.38f,m*.025f,(cal.get(Calendar.HOUR_OF_DAY)%24)/24f,a,fg)
                ring(c,q.cx,q.cy,m*.30f,m*.025f,cal.get(Calendar.MINUTE)/60f,0xFF60A5FA.toInt(),fg)
                ring(c,q.cx,q.cy,m*.22f,m*.025f,cal.get(Calendar.SECOND)/60f,0xFFF59E0B.toInt(),fg)
                c.txt(time,q.cx,q.cy,textP(fg,m*.13f,2));c.txt("$day $month",q.cx,q.h*.90f,textP(alphaOf(fg,.68f),m*.065f))
            }
        }
    }

    private fun dial(q: Q, cx: Float, cy: Float, r: Float, hour: Int, minute: Int, style: Int) {
        val c=q.c; val fg=q.t.fg; val a=q.t.accent
        c.drawCircle(cx,cy,r,fillP(alphaOf(fg,.055f)));c.drawCircle(cx,cy,r,strokeP(alphaOf(fg,.45f),q.m*.014f))
        for(i in 0 until 60){val outer=pol(cx,cy,r*.91f,i*6f);val inner=pol(cx,cy,r*(if(i%5==0).78f else .86f),i*6f);c.drawLine(inner.x,inner.y,outer.x,outer.y,strokeP(alphaOf(fg,if(i%5==0).8f else .32f),q.m*(if(i%5==0).012f else .006f)))}
        if(style==0){for(i in 1..12){val p=pol(cx,cy,r*.68f,i*30f);c.txt(i.toString(),p.x,p.y,textP(fg,r*.15f,1))}}
        val minP=pol(cx,cy,r*.68f,minute*6f);val hourP=pol(cx,cy,r*.48f,(hour%12+minute/60f)*30f)
        c.drawLine(cx,cy,minP.x,minP.y,strokeP(a,q.m*.018f));c.drawLine(cx,cy,hourP.x,hourP.y,strokeP(fg,q.m*.03f));c.drawCircle(cx,cy,q.m*.025f,fillP(a))
    }

    private fun analog(q: Q, k: Int) {
        val cal=Calendar.getInstance();val h=cal.get(Calendar.HOUR_OF_DAY);val m=cal.get(Calendar.MINUTE);val s=cal.get(Calendar.SECOND);val c=q.c;val fg=q.t.fg;val a=q.t.accent;val r=q.m*.37f
        when(k){
            0->{ // Классические цифры на циферблате
                c.drawCircle(q.cx,q.cy,r,fillP(alphaOf(fg,.045f)));c.drawCircle(q.cx,q.cy,r,strokeP(a,q.m*.018f));for(i in 1..12){val p=pol(q.cx,q.cy,r*.78f,i*30f);c.txt(i.toString(),p.x,p.y,textP(fg,q.m*.09f,2))};hand(c,q.cx,q.cy,r*.55f,(h%12+m/60f)*30f,fg,q.m*.035f);hand(c,q.cx,q.cy,r*.79f,m*6f,a,q.m*.018f);c.drawCircle(q.cx,q.cy,q.m*.025f,fillP(a))
            }
            1->{ // Минималистичный циферблат с четырьмя крупными метками
                c.drawCircle(q.cx,q.cy,r,strokeP(alphaOf(fg,.36f),q.m*.012f));for(i in 0..3){val p=pol(q.cx,q.cy,r*.82f,i*90f);c.drawCircle(p.x,p.y,q.m*.028f,fillP(a))};hand(c,q.cx,q.cy,r*.50f,(h%12+m/60f)*30f,fg,q.m*.045f);hand(c,q.cx,q.cy,r*.72f,m*6f,a,q.m*.018f);c.drawCircle(q.cx,q.cy,q.m*.025f,fillP(fg))
            }
            2->{ // Квадратные часы с округлённым корпусом
                c.rrect(q.cx-r,q.cy-r,q.cx+r,q.cy+r,q.m*.10f,strokeP(a,q.m*.018f));for(i in 0..3){val p=pol(q.cx,q.cy,r*.82f,i*90f);c.drawCircle(p.x,p.y,q.m*.02f,fillP(fg))};hand(c,q.cx,q.cy,r*.48f,(h%12+m/60f)*30f,fg,q.m*.035f);hand(c,q.cx,q.cy,r*.74f,m*6f,a,q.m*.017f);c.drawCircle(q.cx,q.cy,q.m*.024f,fillP(a))
            }
            3->{ // Двухцветный циферблат, разделённый на половины
                c.drawArc(RectF(q.cx-r,q.cy-r,q.cx+r,q.cy+r),-90f,180f,true,fillP(alphaOf(a,.22f)));c.drawCircle(q.cx,q.cy,r,strokeP(alphaOf(fg,.55f),q.m*.014f));for(i in 0..11){val p=pol(q.cx,q.cy,r*.82f,i*30f);c.drawCircle(p.x,p.y,q.m*.014f,fillP(fg))};hand(c,q.cx,q.cy,r*.47f,(h%12+m/60f)*30f,fg,q.m*.04f);hand(c,q.cx,q.cy,r*.72f,m*6f,a,q.m*.017f);c.drawCircle(q.cx,q.cy,q.m*.023f,fillP(fg))
            }
            4->{ // Секундная стрелка и крупная дата в центре
                dial(q,q.cx,q.cy,r,h,m,0);hand(c,q.cx,q.cy,r*.82f,s*6f,0xFFEF4444.toInt(),q.m*.009f);c.drawCircle(q.cx,q.cy,q.m*.018f,fillP(0xFFEF4444.toInt()));c.rrect(q.cx-r*.44f,q.cy+r*.25f,q.cx+r*.44f,q.cy+r*.51f,q.m*.025f,fillP(alphaOf(a,.25f)));c.txt(two(cal.get(Calendar.DAY_OF_MONTH)),q.cx,q.cy+r*.38f,textP(fg,q.m*.09f,2))
            }
            5->{ // Большая стрелка часов и тонкая минута
                c.drawCircle(q.cx,q.cy,r,strokeP(alphaOf(fg,.30f),q.m*.012f));for(i in 0..59){val p=pol(q.cx,q.cy,r*.88f,i*6f);val z=pol(q.cx,q.cy,r*(if(i%5==0).76f else .84f),i*6f);c.drawLine(z.x,z.y,p.x,p.y,strokeP(alphaOf(fg,.45f),q.m*(if(i%5==0).012f else .006f)))};hand(c,q.cx,q.cy,r*.47f,(h%12+m/60f)*30f,a,q.m*.055f);hand(c,q.cx,q.cy,r*.78f,m*6f,fg,q.m*.013f);c.drawCircle(q.cx,q.cy,q.m*.025f,fillP(a))
            }
            6->{ // Корпус часов как вытянутый медальон
                val rr=RectF(q.cx-r*.68f,q.cy-r,q.cx+r*.68f,q.cy+r);c.drawRoundRect(rr,r*.25f,r*.25f,fillP(alphaOf(a,.10f)));c.drawRoundRect(rr,r*.25f,r*.25f,strokeP(a,q.m*.016f));dial(q,q.cx,q.cy,r*.68f,h,m,1)
            }
            7->{ // Двойной циферблат: часы и минуты
                val x1=q.w*.30f;val x2=q.w*.70f;val yy=q.cy;val rr=q.m*.23f
                c.drawCircle(x1,yy,rr,strokeP(a,q.m*.02f));ring(c,x1,yy,rr*.84f,q.m*.018f,(h%12)/12f,a,fg);c.txt(two(h%12),x1,yy,textP(fg,q.m*.14f,2))
                c.drawCircle(x2,yy,rr,strokeP(alphaOf(fg,.4f),q.m*.02f));ring(c,x2,yy,rr*.84f,q.m*.018f,m/60f,0xFF60A5FA.toInt(),fg);c.txt(two(m),x2,yy,textP(fg,q.m*.14f,2));c.txt("ЧАСЫ",x1,q.h*.82f,textP(alphaOf(fg,.62f),q.m*.06f,2));c.txt("МИНУТЫ",x2,q.h*.82f,textP(alphaOf(fg,.62f),q.m*.06f,2))
            }
            8->{ // Циферблат без корпуса: точки и длинные тонкие стрелки
                for(i in 0 until 12){val p=pol(q.cx,q.cy,r*.84f,i*30f);c.drawCircle(p.x,p.y,q.m*.02f,fillP(if(i%3==0)a else alphaOf(fg,.55f)))};hand(c,q.cx,q.cy,r*.55f,(h%12+m/60f)*30f,fg,q.m*.018f);hand(c,q.cx,q.cy,r*.80f,m*6f,a,q.m*.010f);hand(c,q.cx,q.cy,r*.91f,s*6f,0xFFEF4444.toInt(),q.m*.006f);c.drawCircle(q.cx,q.cy,q.m*.022f,fillP(fg))
            }
            else->{ // Дуги часов, минут и секунд вместо стрелок
                ring(c,q.cx,q.cy,r,q.m*.025f,(h%12+m/60f)/12f,a,fg);ring(c,q.cx,q.cy,r*.78f,q.m*.025f,m/60f,0xFF38BDF8.toInt(),fg);ring(c,q.cx,q.cy,r*.56f,q.m*.025f,s/60f,0xFFF59E0B.toInt(),fg);c.txt(two(h)+":"+two(m),q.cx,q.cy,textP(fg,q.m*.12f,2))
            }
        }
        // Цифровое время вынесено в свободную верхнюю полосу. Раньше оно
        // накладывалось на нижнюю подпись даты/минут в нескольких вариантах.
        title(q,"${two(h)}:${two(m)}",q.h*.07f,.065f)
    }

    private fun hand(c: Canvas,cx:Float,cy:Float,r:Float,deg:Float,color:Int,width:Float){val p=pol(cx,cy,r,deg);c.drawLine(cx,cy,p.x,p.y,strokeP(color,width))}

    private fun weather(q: Q, k: Int) {
        val w=Data.weather(q.ctx);val c=q.c;val m=q.m;val fg=q.t.fg;val a=q.t.accent;val kind=WxIcon.kind(w.code);val temp=degs(w.temp)
        when(k){
            0->{ // Горизонтальная карточка с пиктограммой слева
                WxIcon.draw(c,kind,q.w*.27f,q.h*.49f,m*.25f,q.t.bg);c.txt(temp,q.w*.68f,q.h*.43f,textP(fg,m*.30f,1));c.txt(w.desc.take(20),q.w*.68f,q.h*.66f,textP(alphaOf(fg,.68f),m*.075f,2));c.txt(w.city.take(20),q.cx,q.h*.88f,textP(a,m*.065f))
            }
            1->{ // Мини-прогноз из трёх температур
                title(q,w.city.ifBlank{"Погода"},q.h*.14f);WxIcon.draw(c,kind,q.cx,q.h*.40f,m*.17f,q.t.bg);c.txt(temp,q.cx,q.h*.67f,textP(fg,m*.23f,2));val vals=listOf(w.lo,w.temp,w.hi);val labs=listOf("МИН","СЕЙЧАС","МАКС");for(i in 0..2){val x=q.w*(.20f+i*.30f);c.rrect(x-m*.105f,q.h*.78f,x+m*.105f,q.h*.94f,m*.04f,fillP(alphaOf(a,if(i==1).24f else .10f)));c.txt(degs(vals[i]),x,q.h*.83f,textP(fg,m*.075f,2));c.txt(labs[i],x,q.h*.90f,textP(alphaOf(fg,.55f),m*.048f,2))}
            }
            2->{ // Температура и два горизонтальных показателя
                c.txt(temp,q.w*.38f,q.h*.37f,textP(fg,m*.35f,1));WxIcon.draw(c,kind,q.w*.76f,q.h*.34f,m*.18f,q.t.bg);c.txt(w.desc.take(24),q.cx,q.h*.57f,textP(alphaOf(fg,.72f),m*.08f));c.txt("Влажность",q.w*.22f,q.h*.73f,textP(alphaOf(fg,.6f),m*.06f));progress(q,q.w*.42f,q.h*.71f,q.w*.43f,w.hum/100f,.04f,0xFF38BDF8.toInt());c.txt("Ветер ${w.wind} м/с",q.cx,q.h*.87f,textP(a,m*.075f,2))
            }
            3->{ // Полоса прогноза по часам
                title(q,w.city.ifBlank{"ПОГОДА"},q.h*.14f);c.txt(temp,q.cx,q.h*.37f,textP(fg,m*.27f,1));val xs=(0..4).map{q.w*(.12f+it*.19f)};for(i in 0..4){val x=xs[i];val code=w.hCode.getOrNull(i)?:w.code;val t=w.hTemp.getOrNull(i)?:w.temp;WxIcon.draw(c,WxIcon.kind(code),x,q.h*.66f,m*.07f,q.t.bg);c.txt(degs(t),x,q.h*.83f,textP(fg,m*.067f,2))}
            }
            4->{ // Две большие боковые метрики
                WxIcon.draw(c,kind,q.cx,q.h*.34f,m*.19f,q.t.bg);c.txt(temp,q.cx,q.h*.63f,textP(fg,m*.25f,1));c.drawLine(q.w*.12f,q.h*.76f,q.w*.88f,q.h*.76f,strokeP(alphaOf(fg,.2f),m*.008f));c.txt("ОЩУЩАЕТСЯ",q.w*.28f,q.h*.88f,textP(alphaOf(fg,.55f),m*.055f,2));c.txt(degs(w.feels),q.w*.72f,q.h*.88f,textP(a,m*.09f,2))
            }
            5->{ // Вертикальная шкала осадков/влажности и состояние
                c.rrect(q.w*.10f,q.h*.18f,q.w*.90f,q.h*.82f,m*.08f,fillP(alphaOf(a,.11f)));WxIcon.draw(c,kind,q.w*.30f,q.h*.42f,m*.18f,q.t.bg);c.txt(temp,q.w*.68f,q.h*.42f,textP(fg,m*.22f,1));c.txt(w.desc.take(18),q.cx,q.h*.64f,textP(fg,m*.075f));progress(q,q.w*.20f,q.h*.74f,q.w*.60f,w.hum/100f,.045f,0xFF38BDF8.toInt());c.txt("Влажность ${w.hum}%",q.cx,q.h*.88f,textP(alphaOf(fg,.62f),m*.065f))
            }
            6->{ // Температура слева, минимальная и максимальная справа
                c.txt(temp,q.w*.33f,q.h*.48f,textP(fg,m*.29f,1));WxIcon.draw(c,kind,q.w*.33f,q.h*.75f,m*.09f,q.t.bg);c.drawLine(q.w*.56f,q.h*.20f,q.w*.56f,q.h*.82f,strokeP(alphaOf(fg,.2f),m*.012f));c.txt("↑ ${degs(w.hi)}",q.w*.75f,q.h*.40f,textP(0xFFEF4444.toInt(),m*.12f,2));c.txt("↓ ${degs(w.lo)}",q.w*.75f,q.h*.60f,textP(0xFF38BDF8.toInt(),m*.12f,2));c.txt(w.city.take(18),q.cx,q.h*.90f,textP(alphaOf(fg,.65f),m*.065f))
            }
            7->{ // Карточка наблюдений: ветер, влажность, ощущается
                title(q,"СЕЙЧАС",q.h*.14f);c.txt(temp,q.cx,q.h*.34f,textP(fg,m*.22f,2));val names=listOf("ВЕТЕР","ВЛАЖН.","ОЩУЩ.");val vals=listOf("${w.wind} м/с","${w.hum}%",degs(w.feels));for(i in 0..2){val y=q.h*(.52f+i*.13f);c.txt(names[i],q.w*.20f,y,textP(alphaOf(fg,.55f),m*.06f,2,Paint.Align.LEFT));c.txt(vals[i],q.w*.80f,y,textP(fg,m*.08f,2,Paint.Align.RIGHT));if(i<2)c.drawLine(q.w*.18f,y+m*.05f,q.w*.82f,y+m*.05f,strokeP(alphaOf(fg,.12f),m*.006f))}
            }
            8->{ // Погодный циферблат с температурой в центре
                ring(c,q.cx,q.cy-m*.02f,m*.36f,m*.025f,w.hum/100f,0xFF38BDF8.toInt(),fg);WxIcon.draw(c,kind,q.cx,q.cy-m*.18f,m*.13f,q.t.bg);c.txt(temp,q.cx,q.cy+m*.16f,textP(fg,m*.18f,2));c.txt("${w.wind} м/с ветер",q.cx,q.h*.88f,textP(alphaOf(fg,.62f),m*.065f))
            }
            else->{ // Компактный прогноз в три горизонтальные строки
                title(q,w.city.ifBlank{"ПОГОДА"},q.h*.14f);val labs=listOf("СЕЙЧАС","МАКСИМУМ","МИНИМУМ");val vals=listOf(temp,degs(w.hi),degs(w.lo));for(i in 0..2){val y=q.h*(.35f+i*.21f);if(i==0)WxIcon.draw(c,kind,q.w*.20f,y,m*.07f,q.t.bg);c.txt(labs[i],q.w*.35f,y,textP(alphaOf(fg,.62f),m*.065f,2,Paint.Align.LEFT));c.txt(vals[i],q.w*.82f,y,textP(fg,m*.10f,2,Paint.Align.RIGHT));c.drawLine(q.w*.12f,y+m*.10f,q.w*.88f,y+m*.10f,strokeP(alphaOf(fg,.12f),m*.006f))}
            }
        }
    }

    private fun calendar(q: Q, k: Int) {
        val cal=Calendar.getInstance();val day=cal.get(Calendar.DAY_OF_MONTH);val month=cal.get(Calendar.MONTH);val year=cal.get(Calendar.YEAR);val first=Calendar.getInstance().apply{set(year,month,1)};val offset=(first.get(Calendar.DAY_OF_WEEK)+5)%7;val count=cal.getActualMaximum(Calendar.DAY_OF_MONTH);val dow=DAYS_FULL[dowMon(cal)];val c=q.c;val fg=q.t.fg;val a=q.t.accent;val m=q.m
        when(k){
            0->{ // Отдельная крупная дата и месяц
                c.rrect(q.w*.10f,q.h*.17f,q.w*.42f,q.h*.82f,m*.08f,fillP(a));c.txt(day.toString(),q.w*.26f,q.h*.43f,textP(0xFFFFFFFF.toInt(),m*.30f,1));c.txt(DAYS_SHORT[dowMon(cal)].uppercase(),q.w*.26f,q.h*.65f,textP(0xFFFFFFFF.toInt(),m*.065f,2));c.txt(MONTHS[month],q.w*.69f,q.h*.42f,textP(fg,m*.12f,2));c.txt(year.toString(),q.w*.69f,q.h*.58f,textP(alphaOf(fg,.60f),m*.085f))
            }
            1->{ // Неделя крупными плитками
                title(q,MONTHS[month].uppercase()+" $year",q.h*.18f);for(i in 0..6){val x=q.w*(.10f+i*.133f);val d=cal.clone() as Calendar;d.set(Calendar.DAY_OF_MONTH,day);d.add(Calendar.DAY_OF_MONTH,i-dowMon(cal));val active=d.get(Calendar.DAY_OF_MONTH)==day && d.get(Calendar.MONTH)==month && d.get(Calendar.YEAR)==year;c.rrect(x-m*.055f,q.h*.33f,x+m*.055f,q.h*.74f,m*.04f,fillP(if(active)a else alphaOf(fg,.08f)));c.txt(DAYS_SHORT[i],x,q.h*.43f,textP(if(active)0xFFFFFFFF.toInt() else alphaOf(fg,.58f),m*.05f,2));c.txt(d.get(Calendar.DAY_OF_MONTH).toString(),x,q.h*.62f,textP(if(active)0xFFFFFFFF.toInt() else fg,m*.09f,2))};c.txt("Сегодня · $day",q.cx,q.h*.88f,textP(a,m*.075f,2))
            }
            2->{ // Полный календарь месяца
                title(q,"${MONTHS[month]} $year",q.h*.13f);val cw=q.w*.115f;val startX=q.cx-cw*3f;for(i in 0..6){c.txt(DAYS_SHORT[i],startX+i*cw,q.h*.25f,textP(alphaOf(fg,.58f),m*.052f,2))};for(d in 1..count){val index=offset+d-1;val row=index/7;val col=index%7;val x=startX+col*cw;val y=q.h*.34f+row*m*.105f;if(d==day)c.drawCircle(x,y,m*.046f,fillP(a));c.txt(d.toString(),x,y,textP(if(d==day)0xFFFFFFFF.toInt() else fg,m*.065f,if(d==day)3 else 0))}
            }
            3->{ // Список дат ближайших дней
                title(q,"БЛИЖАЙШИЕ ДНИ",q.h*.15f);for(i in 0..4){val d=cal.clone() as Calendar;d.add(Calendar.DAY_OF_MONTH,i);val y=q.h*(.30f+i*.13f);if(i==0)c.rrect(q.w*.10f,y-m*.045f,q.w*.90f,y+m*.045f,m*.035f,fillP(alphaOf(a,.18f)));c.txt(DAYS_SHORT[dowMon(d)],q.w*.20f,y,textP(alphaOf(fg,.65f),m*.075f,2));c.txt(two(d.get(Calendar.DAY_OF_MONTH)),q.w*.48f,y,textP(fg,m*.10f,2));c.txt(MONTHS_GEN[d.get(Calendar.MONTH)],q.w*.78f,y,textP(alphaOf(fg,.68f),m*.065f,0,Paint.Align.RIGHT))}
            }
            4->{ // Календарная шкала с выделенным сегодняшним днём
                c.txt("$day",q.cx,q.h*.37f,textP(fg,m*.38f,1));c.txt(MONTHS[month],q.cx,q.h*.57f,textP(a,m*.12f,2));c.drawLine(q.w*.16f,q.h*.70f,q.w*.84f,q.h*.70f,strokeP(alphaOf(fg,.22f),m*.01f));for(i in 0..6){val x=q.w*(.18f+i*.107f);c.drawCircle(x,q.h*.78f,m*.018f,fillP(if(i==dowMon(cal))a else alphaOf(fg,.28f)))};c.txt(dow,q.cx,q.h*.90f,textP(alphaOf(fg,.62f),m*.065f))
            }
            5->{ // Две панели: день недели и дата
                c.rrect(q.w*.10f,q.h*.18f,q.w*.90f,q.h*.82f,m*.10f,fillP(alphaOf(fg,.07f)));c.txt(DAYS_FULL[dowMon(cal)].uppercase(),q.cx,q.h*.32f,textP(a,m*.075f,2));c.txt(day.toString(),q.cx,q.h*.57f,textP(fg,m*.34f,1));c.txt("${MONTHS_GEN[month]}  ·  $year",q.cx,q.h*.75f,textP(alphaOf(fg,.68f),m*.075f))
            }
            6->{ // Горизонтальный календарь с неделей и номером недели
                val week=cal.get(Calendar.WEEK_OF_YEAR);c.txt("НЕДЕЛЯ",q.cx,q.h*.23f,textP(alphaOf(fg,.62f),m*.07f,2));c.txt(week.toString(),q.cx,q.h*.50f,textP(fg,m*.34f,1));c.txt("${MONTHS[month]} $year",q.cx,q.h*.70f,textP(a,m*.085f,2));c.txt("${count-day+1} дней до конца месяца",q.cx,q.h*.86f,textP(alphaOf(fg,.60f),m*.065f))
            }
            7->{ // Неделя в виде горизонтальной линии времени
                title(q,"ЭТА НЕДЕЛЯ",q.h*.16f);val start=cal.clone() as Calendar;start.add(Calendar.DAY_OF_MONTH,-dowMon(cal));for(i in 0..6){val d=start.clone() as Calendar;d.add(Calendar.DAY_OF_MONTH,i);val x=q.w*(.12f+i*.127f);val active=i==dowMon(cal);c.drawCircle(x,q.h*.48f,m*(if(active).055f else .032f),fillP(if(active)a else alphaOf(fg,.22f)));c.txt(DAYS_SHORT[i],x,q.h*.66f,textP(alphaOf(fg,.62f),m*.055f,2));c.txt(d.get(Calendar.DAY_OF_MONTH).toString(),x,q.h*.80f,textP(fg,m*.07f,2))}
            }
            8->{ // Миниатюрный календарь и карточка справа
                val left=q.w*.08f;val cw=q.w*.075f;for(i in 0..6)c.txt(DAYS_SHORT[i].take(1),left+i*cw,q.h*.25f,textP(alphaOf(fg,.55f),m*.05f,2));for(d in 1..count){val z=offset+d-1;val x=left+(z%7)*cw;val y=q.h*.38f+(z/7)*m*.10f;if(d==day)c.drawCircle(x,y,m*.033f,fillP(a));c.txt(d.toString(),x,y,textP(if(d==day)0xFFFFFFFF.toInt() else fg,m*.055f,if(d==day)2 else 0))};c.drawLine(q.w*.64f,q.h*.18f,q.w*.64f,q.h*.82f,strokeP(alphaOf(fg,.2f),m*.01f));c.txt("$day",q.w*.80f,q.h*.43f,textP(fg,m*.20f,1));c.txt(MONTHS_GEN[month],q.w*.80f,q.h*.60f,textP(a,m*.07f,2))
            }
            else->{ // Календарная карточка с датой и прогрессом месяца
                val f=day.toFloat()/count;title(q,MONTHS[month].uppercase()+" $year",q.h*.20f);c.txt("$day / $count",q.cx,q.h*.48f,textP(fg,m*.22f,2));progress(q,q.w*.14f,q.h*.65f,q.w*.72f,f,.07f,a);c.txt("${(f*100).toInt()}% месяца прошло",q.cx,q.h*.82f,textP(alphaOf(fg,.65f),m*.07f))
            }
        }
    }

    private fun photoInto(q: Q,bmp:Bitmap?,rect:RectF,round:Float,circle:Boolean=false){
        val c=q.c;val save=c.save();val path=Path();if(circle)path.addCircle(rect.centerX(),rect.centerY(),min(rect.width(),rect.height())/2f,Path.Direction.CW) else path.addRoundRect(rect,round,round,Path.Direction.CW);c.clipPath(path)
        if(bmp!=null){val k=max(rect.width()/bmp.width.toFloat(),rect.height()/bmp.height.toFloat());val sw=rect.width()/k;val sh=rect.height()/k;val sx=(bmp.width-sw)/2f;val sy=(bmp.height-sh)/2f;c.drawBitmap(bmp,Rect(sx.toInt(),sy.toInt(),(sx+sw).toInt(),(sy+sh).toInt()),rect,Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))}else{val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{shader=LinearGradient(rect.left,rect.top,rect.right,rect.bottom,0xFF5878A5.toInt(),0xFFE9A5BD.toInt(),Shader.TileMode.CLAMP)};c.drawRect(rect,p)}
        c.restoreToCount(save);c.drawRoundRect(rect,round,round,strokeP(alphaOf(0xFFFFFFFF.toInt(),.35f),q.m*.008f))
    }

    private fun photo(q: Q,k: Int){
        val f=Store.bgFile(q.ctx,q.id);val bmp=if(q.id!=0&&f.exists())SafeBitmap.decodeSampled(f, 1600) else null;val c=q.c;val m=q.m;val pad=m*.07f;val day=Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        try{when(k){
            0->{ // Два кадра: узкий слева и крупный справа
                photoInto(q,bmp,RectF(q.w*.06f,q.h*.22f,q.w*.43f,q.h*.78f),m*.04f);photoInto(q,bmp,RectF(q.w*.47f,q.h*.12f,q.w*.94f,q.h*.88f),m*.05f)
            }
            1->{ // Фото в круглом медальоне
                photoInto(q,bmp,RectF(q.cx-m*.34f,q.cy-m*.34f,q.cx+m*.34f,q.cy+m*.34f),m*.34f,true);c.drawCircle(q.cx,q.cy,m*.39f,strokeP(q.t.accent,m*.025f));c.txt("МОМЕНТ",q.cx,q.h*.91f,textP(alphaOf(q.t.fg,.66f),m*.065f,2))
            }
            2->{ // Два фото-окна в асимметричной раскладке
                photoInto(q,bmp,RectF(q.w*.08f,q.h*.10f,q.w*.62f,q.h*.90f),m*.06f);photoInto(q,bmp,RectF(q.w*.67f,q.h*.20f,q.w*.92f,q.h*.52f),m*.035f);photoInto(q,bmp,RectF(q.w*.67f,q.h*.58f,q.w*.92f,q.h*.90f),m*.035f)
            }
            3->{ // Панорамный кадр с цветной подписью
                photoInto(q,bmp,RectF(q.w*.06f,q.h*.08f,q.w*.94f,q.h*.70f),m*.07f);c.rrect(q.w*.12f,q.h*.75f,q.w*.88f,q.h*.91f,m*.05f,fillP(alphaOf(q.t.accent,.20f)));c.txt("МОЁ ФОТО  ·  $day",q.cx,q.h*.83f,textP(q.t.fg,m*.075f,2))
            }
            4->{ // Диагональная полароидная карточка
                c.save();c.rotate(-5f,q.cx,q.cy);c.rrect(q.w*.11f,q.h*.07f,q.w*.89f,q.h*.93f,m*.035f,fillP(0xFFF8FAFC.toInt()));photoInto(q,bmp,RectF(q.w*.16f,q.h*.12f,q.w*.84f,q.h*.76f),m*.015f);c.drawLine(q.w*.35f,q.h*.84f,q.w*.65f,q.h*.84f,strokeP(0xFF94A3B8.toInt(),m*.012f));c.restore()
            }
            5->{ // Полоса фото сверху и подпись снизу
                photoInto(q,bmp,RectF(0f,0f,q.w,q.h*.67f),0f);c.txt("КАДР № $day",q.cx,q.h*.82f,textP(q.t.fg,m*.10f,2));c.txt("СОХРАНЁННЫЙ МОМЕНТ",q.cx,q.h*.92f,textP(alphaOf(q.t.fg,.58f),m*.055f,2))
            }
            6->{ // Фото с боковой цветовой полосой
                photoInto(q,bmp,RectF(q.w*.18f,q.h*.08f,q.w*.94f,q.h*.92f),m*.05f);c.rrect(q.w*.06f,q.h*.17f,q.w*.13f,q.h*.83f,m*.03f,fillP(q.t.accent));c.txt("$day",q.w*.095f,q.cy,textP(if(lum(q.t.accent)>.55f)0xFF111827.toInt() else 0xFFFFFFFF.toInt(),m*.085f,2))
            }
            7->{ // Квадратный кадр и три мини-полосы
                photoInto(q,bmp,RectF(q.cx-m*.32f,q.cy-m*.32f,q.cx+m*.32f,q.cy+m*.32f),m*.025f);for(i in 0..2){val y=q.h*.15f+i*m*.10f;c.drawLine(q.w*.12f,y,q.w*.28f,y,strokeP(if(i==1)q.t.accent else alphaOf(q.t.fg,.2f),m*.012f))};for(i in 0..2){val y=q.h*.15f+i*m*.10f;c.drawLine(q.w*.72f,y,q.w*.88f,y,strokeP(if(i==1)q.t.accent else alphaOf(q.t.fg,.2f),m*.012f))}
            }
            8->{ // Фото как открытка с заголовком
                c.rrect(q.w*.06f,q.h*.06f,q.w*.94f,q.h*.94f,m*.07f,fillP(alphaOf(q.t.fg,.09f)));c.txt("ГАЛЕРЕЯ",q.cx,q.h*.16f,textP(q.t.accent,m*.065f,2));photoInto(q,bmp,RectF(q.w*.12f,q.h*.24f,q.w*.88f,q.h*.78f),m*.04f);c.txt("$day",q.w*.80f,q.h*.87f,textP(q.t.fg,m*.07f,2))
            }
            else->{ // Полноэкранный кадр с плавающей датой
                photoInto(q,bmp,RectF(0f,0f,q.w,q.h),m*.06f);c.rrect(q.w*.08f,q.h*.76f,q.w*.56f,q.h*.92f,m*.05f,fillP(0x99000000.toInt()));c.txt("$day",q.w*.32f,q.h*.84f,textP(0xFFFFFFFF.toInt(),m*.13f,2))
            }
        }}finally{bmp?.recycle()}
        if(bmp==null&&q.id!=0)c.txt("Добавь фото",q.cx,q.cy,textP(0xFFFFFFFF.toInt(),m*.09f,2))
    }

    private fun note(q: Q,k:Int){
        val raw=if(q.id==0)"" else Store.str(q.ctx,"note_${q.id}");val text=raw.ifBlank{"Твоя заметка появится здесь после настройки виджета."};val c=q.c;val m=q.m;val fg=q.t.fg;val a=q.t.accent;val pad=m*.09f
        when(k){
            0->{ // Два столбца с цветной маркерной линией
                c.rrect(q.w*.08f,q.h*.13f,q.w*.13f,q.h*.87f,m*.02f,fillP(a));drawWrapped(q,text,q.w*.19f,q.h*.18f,q.w*.72f,q.h*.68f,m*.085f,fg)
            }
            1->{ // Крупная кавычка и курсивный текст
                // Кавычка служит отдельным верхним акцентом, а текст начинается ниже.
                // Старый крупный знак стоял поверх первой строки заметки.
                c.txt("“",q.w*.17f,q.h*.25f,textP(alphaOf(a,.55f),m*.24f,3))
                drawWrapped(q,text,q.w*.13f,q.h*.38f,q.w*.74f,q.h*.48f,m*.082f,fg,true)
            }
            2->{ // Карточка со шапкой и текстовым блоком
                c.rrect(q.w*.08f,q.h*.10f,q.w*.92f,q.h*.90f,m*.07f,fillP(alphaOf(fg,.07f)));c.rrect(q.w*.08f,q.h*.10f,q.w*.92f,q.h*.28f,m*.07f,fillP(alphaOf(a,.25f)));c.txt("ЗАМЕТКА",q.w*.16f,q.h*.20f,textP(fg,m*.08f,2,Paint.Align.LEFT));drawWrapped(q,text,q.w*.16f,q.h*.36f,q.w*.68f,q.h*.48f,m*.08f,fg)
            }
            3->{ // Текст на широкой линованной бумаге
                val lh=m*.13f;var y=q.h*.24f;while(y<q.h*.88f){c.drawLine(q.w*.10f,y,q.w*.90f,y,strokeP(alphaOf(a,.23f),m*.006f));y+=lh};drawWrapped(q,text,q.w*.13f,q.h*.15f,q.w*.74f,q.h*.65f,m*.078f,fg)
            }
            4->{ // Пружинный блокнот, текст смещён вправо
                c.rrect(q.w*.14f,q.h*.12f,q.w*.92f,q.h*.88f,m*.04f,fillP(alphaOf(fg,.055f)));for(i in 0..5){val y=q.h*(.20f+i*.12f);c.drawCircle(q.w*.12f,y,m*.025f,strokeP(a,m*.012f))};drawWrapped(q,text,q.w*.22f,q.h*.20f,q.w*.62f,q.h*.60f,m*.075f,fg)
            }
            5->{ // Стикер с большим цветным номером
                c.rrect(q.w*.09f,q.h*.12f,q.w*.91f,q.h*.88f,m*.08f,fillP(alphaOf(a,.13f)));c.txt("✎",q.w*.20f,q.h*.27f,textP(a,m*.16f,2));drawWrapped(q,text,q.w*.18f,q.h*.38f,q.w*.66f,q.h*.42f,m*.08f,fg)
            }
            6->{ // Чистый минимализм с подчеркиванием заголовка
                c.txt("МОЯ ЗАПИСЬ",pad,q.h*.20f,textP(a,m*.075f,3,Paint.Align.LEFT));c.drawLine(pad,q.h*.28f,q.w-pad,q.h*.28f,strokeP(alphaOf(a,.60f),m*.012f));drawWrapped(q,text,pad,q.h*.37f,q.w-2*pad,q.h*.45f,m*.085f,fg)
            }
            7->{ // Боковая полоса и короткие выделенные строки
                c.rrect(q.w*.08f,q.h*.10f,q.w*.92f,q.h*.90f,m*.06f,fillP(alphaOf(fg,.06f)));c.rrect(q.w*.08f,q.h*.10f,q.w*.18f,q.h*.90f,m*.04f,fillP(a));drawWrapped(q,text,q.w*.25f,q.h*.20f,q.w*.60f,q.h*.62f,m*.08f,fg)
            }
            8->{ // Разделённая композиция: заголовок и тело
                c.txt("ЗАПОМНИ",q.cx,q.h*.24f,textP(a,m*.08f,3));c.drawLine(q.w*.35f,q.h*.34f,q.w*.65f,q.h*.34f,strokeP(alphaOf(fg,.25f),m*.01f));drawWrapped(q,text,q.w*.13f,q.h*.43f,q.w*.74f,q.h*.38f,m*.085f,fg)
            }
            else->{ // Текст по центру в мягком стеклянном поле
                c.rrect(q.w*.10f,q.h*.10f,q.w*.90f,q.h*.90f,m*.14f,fillP(alphaOf(fg,.075f)));c.rrect(q.w*.10f,q.h*.10f,q.w*.90f,q.h*.90f,m*.14f,strokeP(alphaOf(a,.48f),m*.012f));drawWrapped(q,text,q.w*.17f,q.h*.22f,q.w*.66f,q.h*.56f,m*.09f,fg)
            }
        }
    }

    private fun drawWrapped(q:Q,text:String,l:Float,t:Float,w:Float,h:Float,size:Float,color:Int,italic:Boolean=false){
        val tp=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{this.color=color;textSize=size;typeface=android.graphics.Typeface.create("sans-serif",if(italic)android.graphics.Typeface.ITALIC else android.graphics.Typeface.NORMAL)}
        val layout=StaticLayout.Builder.obtain(text,0,text.length,tp,w.toInt().coerceAtLeast(10)).setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(max(1,(h/(size*1.25f)).toInt())).setEllipsize(TextUtils.TruncateAt.END).build()
        q.c.save();q.c.translate(l,t);layout.draw(q.c);q.c.restore()
    }

    private fun days(q: Q,k:Int){
        val today = LocalDate.now()
        val targetEpoch = if (q.id == 0) 0L else Store.long(q.ctx, "dd_${q.id}", 0L)
        val target = if (targetEpoch == 0L) today.plusDays(120) else LocalDate.ofEpochDay(targetEpoch)
        val startEpoch = if (q.id == 0) 0L else Store.long(q.ctx, "ds_${q.id}", 0L)
        val start = if (startEpoch == 0L) today.minusDays(60) else LocalDate.ofEpochDay(startEpoch)
        val title = (if (q.id == 0) "" else Store.str(q.ctx, "dt_${q.id}")).ifBlank { "Мой день" }
        val signed = ChronoUnit.DAYS.between(today, target).toInt()
        val n = abs(signed)
        val left = if (signed >= 0) "осталось" else "прошло"
        val total = ChronoUnit.DAYS.between(start, target).coerceAtLeast(1L)
        val passed = ChronoUnit.DAYS.between(start, today)
        val progress0 = if (signed < 0) 1f else (passed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val c=q.c;val m=q.m;val fg=q.t.fg;val a=q.t.accent
        when(k){
            0->{ // Карточка обратного отсчёта
                c.rrect(q.w*.08f,q.h*.12f,q.w*.92f,q.h*.88f,m*.08f,fillP(alphaOf(a,.16f)));c.txt(title,q.cx,q.h*.25f,textP(fg,m*.09f,2));c.txt(n.toString(),q.cx,q.h*.53f,textP(fg,m*.38f,1));c.txt("дней $left",q.cx,q.h*.73f,textP(a,m*.09f,2));progress(q,q.w*.18f,q.h*.81f,q.w*.64f,progress0,.035f,a)
            }
            1->{ // Календарная плитка с целевой датой
                c.rrect(q.w*.10f,q.h*.13f,q.w*.90f,q.h*.87f,m*.08f,strokeP(alphaOf(a,.60f),m*.016f));c.rrect(q.w*.10f,q.h*.13f,q.w*.90f,q.h*.32f,m*.08f,fillP(a));c.txt("ЦЕЛЕВАЯ ДАТА",q.cx,q.h*.22f,textP(if(lum(a)>.55f)0xFF111827.toInt() else 0xFFFFFFFF.toInt(),m*.07f,2));c.txt("${target.dayOfMonth}",q.cx,q.h*.56f,textP(fg,m*.30f,1));c.txt("${MONTHS_GEN[target.monthValue-1]} ${target.year}",q.cx,q.h*.74f,textP(alphaOf(fg,.70f),m*.075f))
            }
            2->{ // Два числовых блока
                val vals=listOf(n/30,n%30);val labs=listOf("МЕСЯЦЕВ","ДНЕЙ");for(i in 0..1){val x=q.w*(.30f+i*.40f);c.rrect(x-m*.16f,q.h*.22f,x+m*.16f,q.h*.75f,m*.07f,fillP(alphaOf(if(i==0)a else fg,.12f)));c.txt(vals[i].toString(),x,q.h*.48f,textP(fg,m*.20f,2));c.txt(labs[i],x,q.h*.65f,textP(alphaOf(fg,.6f),m*.06f,2))};c.txt(title,q.cx,q.h*.88f,textP(a,m*.075f,2))
            }
            3->{ // Вертикальная шкала прогресса
                c.txt(title,q.w*.18f,q.h*.18f,textP(fg,m*.08f,2,Paint.Align.LEFT));c.txt(n.toString(),q.w*.18f,q.h*.55f,textP(fg,m*.34f,1,Paint.Align.LEFT));c.txt("дней $left",q.w*.18f,q.h*.73f,textP(alphaOf(fg,.65f),m*.08f,0,Paint.Align.LEFT));val x=q.w*.82f;c.rrect(x-m*.055f,q.h*.18f,x+m*.055f,q.h*.82f,m*.04f,fillP(alphaOf(fg,.12f)));c.rrect(x-m*.055f,q.h*(.82f-.64f*progress0),x+m*.055f,q.h*.82f,m*.04f,fillP(a))
            }
            4->{ // Крупная цифра и дата внизу
                c.txt("$n",q.cx,q.h*.43f,textP(fg,m*.42f,1));c.txt("$left",q.cx,q.h*.62f,textP(a,m*.10f,2));c.drawLine(q.w*.22f,q.h*.72f,q.w*.78f,q.h*.72f,strokeP(alphaOf(fg,.22f),m*.01f));c.txt("${target.dayOfMonth} ${MONTHS_GEN[target.monthValue-1]}",q.cx,q.h*.84f,textP(alphaOf(fg,.68f),m*.07f))
            }
            5->{ // Горизонтальный счётчик с флажком
                c.rrect(q.w*.10f,q.h*.20f,q.w*.90f,q.h*.78f,m*.09f,fillP(alphaOf(a,.14f)));c.txt("⚑",q.w*.25f,q.h*.48f,textP(a,m*.23f,2));c.txt(n.toString(),q.w*.62f,q.h*.48f,textP(fg,m*.32f,1));c.txt("$title",q.cx,q.h*.67f,textP(alphaOf(fg,.68f),m*.075f))
            }
            6->{ // Лента недели до даты
                c.txt(n.toString(),q.cx,q.h*.34f,textP(fg,m*.30f,1));c.txt("дней $left",q.cx,q.h*.50f,textP(alphaOf(fg,.68f),m*.08f));val count=7;for(i in 0 until count){val x=q.w*(.16f+i*.113f);c.drawCircle(x,q.h*.70f,m*.035f,fillP(if(i<(n%7))a else alphaOf(fg,.16f)))};c.txt(title,q.cx,q.h*.88f,textP(a,m*.075f,2))
            }
            7->{ // Три кольца: недели, месяцы, дни
                ring(c,q.cx,q.cy-m*.02f,m*.37f,m*.028f,progress0,a,fg);ring(c,q.cx,q.cy-m*.02f,m*.28f,m*.028f,(n%30)/30f,0xFF38BDF8.toInt(),fg);ring(c,q.cx,q.cy-m*.02f,m*.19f,m*.028f,(n%7)/7f,0xFFF59E0B.toInt(),fg);c.txt(n.toString(),q.cx,q.cy-m*.02f,textP(fg,m*.20f,1));c.txt(title,q.cx,q.h*.90f,textP(alphaOf(fg,.65f),m*.065f))
            }
            8->{ // Линия событий: сегодня и цель
                c.drawLine(q.w*.18f,q.h*.49f,q.w*.82f,q.h*.49f,strokeP(alphaOf(fg,.25f),m*.018f));c.drawCircle(q.w*.20f,q.h*.49f,m*.06f,fillP(a));c.drawCircle(q.w*.80f,q.h*.49f,m*.06f,fillP(alphaOf(a,.45f)));c.txt("СЕГОДНЯ",q.w*.20f,q.h*.30f,textP(alphaOf(fg,.65f),m*.06f,2));c.txt("ЦЕЛЬ",q.w*.80f,q.h*.30f,textP(alphaOf(fg,.65f),m*.06f,2));c.txt(n.toString(),q.cx,q.h*.72f,textP(fg,m*.24f,2));c.txt("$left · $title",q.cx,q.h*.88f,textP(a,m*.07f,2))
            }
            else->{ // Счётчик в типографской рамке
                c.drawRoundRect(RectF(q.w*.08f,q.h*.13f,q.w*.92f,q.h*.87f),m*.10f,m*.10f,strokeP(alphaOf(a,.45f),m*.015f));c.txt("$title",q.cx,q.h*.27f,textP(a,m*.075f,2));c.txt(n.toString(),q.cx,q.h*.54f,textP(fg,m*.38f,1));c.txt("${Library.plural(n,"день","дня","дней")} $left",q.cx,q.h*.76f,textP(alphaOf(fg,.68f),m*.075f))
            }
        }
    }

    private data class Metric(val title:String,val value:String,val sub:String,val fraction:Float,val status:String)
    private fun metricData(q:Q,kind:Int):Metric=when(kind){
        0->{val fs=StatFs(Environment.getDataDirectory().path);val total=fs.totalBytes.coerceAtLeast(1L);val used=(total-fs.availableBytes).coerceAtLeast(0L);val f=used.toFloat()/total;Metric("Хранилище",String.format(Locale.getDefault(),"%.1f ГБ",used/1073741824.0),"из %.1f ГБ".format(Locale.getDefault(),total/1073741824.0),f,"Занято")}
        1->{val am=q.ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager;val info=ActivityManager.MemoryInfo();am.getMemoryInfo(info);val total=info.totalMem.coerceAtLeast(1L);val used=(total-info.availMem).coerceAtLeast(0L);val f=used.toFloat()/total;Metric("Оперативная память",String.format(Locale.getDefault(),"%.1f ГБ",used/1073741824.0),"из %.1f ГБ".format(Locale.getDefault(),total/1073741824.0),f,"Используется")}
        2->{val cm=q.ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager;val caps=cm.getNetworkCapabilities(cm.activeNetwork);val status=when{caps==null->"Нет подключения";caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"Wi-Fi";caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"Мобильная сеть";caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)->"Ethernet";else->"Подключено"};Metric("Интернет",if(caps==null)"OFF" else "ON",status,if(caps==null)0f else 1f,if(caps==null)"Офлайн" else "В сети")}
        else->{val cal=Calendar.getInstance();val min=cal.get(Calendar.HOUR_OF_DAY)*60+cal.get(Calendar.MINUTE);val f=min/1440f;Metric("Фокус дня","${(f*100).toInt()}%","Осталось ${((1440-min)/60)} ч ${((1440-min)%60)} мин",f,"День в процессе")}
    }

    /** 20 реальных компоновок для системных карточек; меняются не только цвета/рамки. */
    private fun metric(q:Q,kind:Int,v:Int){
        val d=metricData(q,kind);val c=q.c;val fg=q.t.fg;val a=q.t.accent;val m=q.m;val f=d.fraction.coerceIn(0f,1f);val v0=d.value
        when(v){
            0->{c.txt(v0,q.cx,q.h*.40f,textP(fg,m*.28f,1));c.txt(d.title,q.cx,q.h*.62f,textP(a,m*.085f,2));progress(q,q.w*.12f,q.h*.76f,q.w*.76f,f,.055f)}
            1->{ring(c,q.cx,q.h*.45f,m*.25f,m*.055f,f,a,fg);c.txt(v0,q.cx,q.h*.45f,textP(fg,m*.14f,2));c.txt(d.sub,q.cx,q.h*.82f,textP(alphaOf(fg,.65f),m*.065f),q.w*.72f)}
            2->{c.rrect(q.w*.08f,q.h*.12f,q.w*.92f,q.h*.88f,m*.08f,fillP(alphaOf(a,.12f)));c.txt(d.title,q.cx,q.h*.26f,textP(alphaOf(fg,.70f),m*.08f,2));c.txt(v0,q.cx,q.h*.53f,textP(fg,m*.28f,1));c.txt(d.sub,q.cx,q.h*.70f,textP(alphaOf(fg,.65f),m*.07f));progress(q,q.w*.18f,q.h*.79f,q.w*.64f,f,.04f)}
            3->{c.txt(d.title,q.w*.12f,q.h*.22f,textP(a,m*.075f,2,Paint.Align.LEFT));c.txt(v0,q.w*.12f,q.h*.50f,textP(fg,m*.28f,1,Paint.Align.LEFT));c.txt(d.sub,q.w*.12f,q.h*.69f,textP(alphaOf(fg,.62f),m*.07f,0,Paint.Align.LEFT));c.drawLine(q.w*.12f,q.h*.80f,q.w*.88f,q.h*.80f,strokeP(alphaOf(fg,.18f),m*.01f));c.drawCircle(q.w*.82f,q.h*.47f,m*.08f,fillP(a))}
            4->{val cols=10;val gap=q.w*.018f;val bw=(q.w*.78f-gap*(cols-1))/cols;for(i in 0 until cols){val h0=m*(.09f+.15f*((i+1)/10f));val x=q.w*.11f+i*(bw+gap);c.rrect(x,q.h*.76f-h0,x+bw,q.h*.76f,m*.02f,fillP(if(i<=(f*10).toInt())a else alphaOf(fg,.12f)))};c.txt(v0,q.cx,q.h*.30f,textP(fg,m*.25f,1));c.txt(d.title,q.cx,q.h*.46f,textP(alphaOf(fg,.65f),m*.07f,2))}
            5->{val r=m*.23f;val cy=q.h*.70f;val rect=RectF(q.cx-r,cy-r,q.cx+r,cy+r);c.drawArc(rect,180f,180f,false,strokeP(alphaOf(fg,.15f),m*.055f));c.drawArc(rect,180f,180f*f,false,strokeP(a,m*.055f));c.txt(v0,q.cx,q.h*.38f,textP(fg,m*.21f,2),q.w*.70f);c.txt(d.title,q.cx,q.h*.18f,textP(alphaOf(fg,.65f),m*.075f,2))}
            6->{val gap=q.w*.025f;val bw=(q.w*.82f-gap)/2;for(i in 0..1){val x=q.w*.08f+i*(bw+gap);c.rrect(x,q.h*.20f,x+bw,q.h*.80f,m*.06f,fillP(alphaOf(if(i==0)a else fg,.12f)));c.txt(if(i==0)d.title else d.status,x+bw/2,q.h*.36f,textP(alphaOf(fg,.6f),m*.065f,2),bw*.86f);c.txt(if(i==0)v0 else d.sub,x+bw/2,q.h*.58f,textP(fg,m*.11f,2),bw*.86f)}}
            7->{c.txt(d.status.uppercase(),q.cx,q.h*.22f,textP(a,m*.075f,2));c.txt(v0,q.cx,q.h*.52f,textP(fg,m*.30f,1));c.txt(d.sub,q.cx,q.h*.70f,textP(alphaOf(fg,.65f),m*.07f));c.drawLine(q.w*.18f,q.h*.82f,q.w*.82f,q.h*.82f,strokeP(alphaOf(fg,.18f),m*.012f))}
            8->{val x=q.w*.22f;c.rrect(x,q.h*.18f,x+m*.12f,q.h*.82f,m*.06f,fillP(alphaOf(fg,.12f)));c.rrect(x,q.h*(.82f-.64f*f),x+m*.12f,q.h*.82f,m*.06f,fillP(a));c.txt(v0,q.w*.66f,q.h*.46f,textP(fg,m*.22f,1));c.txt(d.title,q.w*.66f,q.h*.64f,textP(alphaOf(fg,.65f),m*.07f,2))}
            9->{c.txt(d.title,q.cx,q.h*.18f,textP(alphaOf(fg,.65f),m*.08f,2));c.txt(v0,q.cx,q.h*.50f,textP(fg,m*.31f,1));val count=8;for(i in 0 until count){val x=q.w*(.16f+i*.097f);c.drawCircle(x,q.h*.77f,m*.025f,fillP(if(i<(f*count).toInt())a else alphaOf(fg,.14f)))};c.txt(d.sub,q.cx,q.h*.90f,textP(alphaOf(fg,.60f),m*.06f))}
            10->{ // Большой боковой акцент, число сдвинуто вправо
                c.rrect(q.w*.08f,q.h*.14f,q.w*.30f,q.h*.86f,m*.06f,fillP(a));c.txt(if(kind==2)"◎" else "◉",q.w*.19f,q.cy,textP(0xFFFFFFFF.toInt(),m*.18f,2));c.txt(v0,q.w*.67f,q.h*.46f,textP(fg,m*.18f,1),q.w*.48f);c.txt(d.title,q.w*.67f,q.h*.64f,textP(alphaOf(fg,.65f),m*.065f,2),q.w*.48f)
            }
            11->{ // Две строки данных с круговым индикатором
                title(q,d.title,q.h*.16f);ring(c,q.w*.25f,q.h*.55f,m*.18f,m*.04f,f,a,fg);c.txt("${(f*100).toInt()}%",q.w*.25f,q.h*.55f,textP(fg,m*.10f,2),q.w*.30f);c.txt(v0,q.w*.70f,q.h*.46f,textP(fg,m*.12f,1),q.w*.48f);c.txt(d.sub,q.w*.70f,q.h*.67f,textP(alphaOf(fg,.62f),m*.06f),q.w*.48f)
            }
            12->{ // Карточка с тремя цветными столбцами
                val labels=listOf(d.title,d.status,d.sub);for(i in 0..2){val x=q.w*(.08f+i*.30f);c.rrect(x,q.h*.20f,x+q.w*.24f,q.h*.80f,m*.05f,fillP(alphaOf(if(i==1)a else fg,.09f)));c.drawCircle(x+q.w*.12f,q.h*.38f,m*.045f,fillP(if(i==0)a else alphaOf(fg,.4f)));c.txt(labels[i].take(13),x+q.w*.12f,q.h*.63f,textP(fg,m*.058f,2),q.w*.20f)};c.txt(v0,q.cx,q.h*.91f,textP(a,m*.07f,2),q.w*.72f)
            }
            13->{ // Полукольцо сверху и отдельная подпись снизу
                val r=m*.23f;val cy=q.h*.70f;val rect=RectF(q.cx-r,cy-r,q.cx+r,cy+r);c.drawArc(rect,180f,180f,false,strokeP(alphaOf(fg,.12f),m*.045f));c.drawArc(rect,180f,180f*f,false,strokeP(a,m*.045f));c.txt(v0,q.cx,q.h*.38f,textP(fg,m*.18f,2),q.w*.70f);c.txt(d.status,q.cx,q.h*.88f,textP(alphaOf(fg,.65f),m*.065f,2),q.w*.70f)
            }
            14->{ // Вертикальная карточка-список из трёх строк
                val rows=listOf(d.title to v0,d.status to d.sub,"Загрузка" to "${(f*100).toInt()}%");for(i in rows.indices){val y=q.h*(.28f+i*.23f);c.txt(rows[i].first,q.w*.15f,y,textP(alphaOf(fg,.58f),m*.055f,2,Paint.Align.LEFT),q.w*.32f);c.txt(rows[i].second,q.w*.85f,y,textP(fg,m*.055f,2,Paint.Align.RIGHT),q.w*.32f);c.drawLine(q.w*.14f,y+m*.08f,q.w*.86f,y+m*.08f,strokeP(alphaOf(fg,.14f),m*.006f))}
            }
            15->{ // Плотная матрица из двадцати ячеек
                c.txt(v0,q.cx,q.h*.27f,textP(fg,m*.22f,1));val n=20;for(i in 0 until n){val x=q.w*.16f+(i%10)*q.w*.075f;val y=q.h*.54f+(i/10)*m*.12f;c.rrect(x,y,x+q.w*.045f,y+m*.065f,m*.012f,fillP(if(i<(f*n).toInt())a else alphaOf(fg,.12f)))};c.txt(d.title,q.cx,q.h*.86f,textP(alphaOf(fg,.65f),m*.07f,2))
            }
            16->{ // Число внутри овальной панели, тонкая шкала сверху
                c.rrect(q.w*.13f,q.h*.27f,q.w*.87f,q.h*.70f,m*.20f,fillP(alphaOf(a,.18f)));c.txt(v0,q.cx,q.h*.48f,textP(fg,m*.23f,2));progress(q,q.w*.20f,q.h*.78f,q.w*.60f,f,.035f,a);title(q,d.title,q.h*.16f)
            }
            17->{ // Круглая шкала слева и две строки справа
                c.drawCircle(q.w*.25f,q.cy,m*.17f,fillP(alphaOf(a,.14f)));ring(c,q.w*.25f,q.cy,m*.16f,m*.03f,f,a,fg);c.txt("${(f*100).toInt()}%",q.w*.25f,q.cy,textP(fg,m*.075f,2),q.w*.28f);c.txt(v0,q.w*.70f,q.h*.46f,textP(fg,m*.17f,1),q.w*.48f);c.txt(d.sub,q.w*.70f,q.h*.65f,textP(alphaOf(fg,.62f),m*.055f),q.w*.48f)
            }
            18->{ // Выделенный статус в шапке и крупное значение
                c.rrect(q.w*.08f,q.h*.12f,q.w*.92f,q.h*.32f,m*.06f,fillP(alphaOf(a,.20f)));c.txt(d.status.uppercase(),q.cx,q.h*.22f,textP(fg,m*.07f,2));c.txt(v0,q.cx,q.h*.57f,textP(fg,m*.27f,1));c.txt(d.title,q.cx,q.h*.78f,textP(alphaOf(fg,.65f),m*.07f,2));
            }
            else->{ // Плиточная композиция с пиктограммой-полосой
                for(i in 0..3){val x=q.w*(.12f+i*.20f);c.rrect(x,q.h*.22f,x+q.w*.15f,q.h*.75f,m*.045f,fillP(alphaOf(if(i==((f*4).toInt().coerceAtMost(3)))a else fg,.11f)));c.drawCircle(x+q.w*.075f,q.h*.38f,m*.022f,fillP(if(i==((f*4).toInt().coerceAtMost(3)))a else alphaOf(fg,.45f)));c.txt("${i+1}",x+q.w*.075f,q.h*.61f,textP(fg,m*.07f,2))};c.txt(v0,q.cx,q.h*.89f,textP(fg,m*.08f,2))
            }
        }
    }
}
