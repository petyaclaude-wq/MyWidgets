package com.petya.mywidgets
import android.graphics.RectF
import kotlin.math.min

/** 21 компоновка папок. Вариант 20 — отдельно запрошенная папка 2×4. */
object DrawFolder {
    private val SAMPLE=intArrayOf(0xFFFB7185.toInt(),0xFF60A5FA.toInt(),0xFF34D399.toInt(),0xFFFBBF24.toInt(),0xFFA78BFA.toInt(),0xFFF472B6.toInt(),0xFF22D3EE.toInt(),0xFFF97316.toInt())
    private fun cell(cx:Float,cy:Float,side:Float)=RectF(cx-side/2f,cy-side/2f,cx+side/2f,cy+side/2f)
    private fun at(w:Float,h:Float,x:Float,y:Float,side:Float)=cell(w*x,h*y,min(w,h)*side)
    private fun grid(l:Float,t:Float,r:Float,b:Float,cols:Int,rows:Int,fill:Float):List<RectF>{
        val cw=(r-l)/cols;val ch=(b-t)/rows;val s=min(cw,ch)*(fill*1.10f).coerceAtMost(.92f)
        val out=ArrayList<RectF>();for(i in 0 until rows)for(j in 0 until cols)out.add(cell(l+cw*(j+.5f),t+ch*(i+.5f),s));return out
    }
    fun layout(v:Int,w:Float,h:Float):List<RectF>{
        val m=min(w,h);return when(v.coerceIn(0,20)){
            0->listOf(at(w,h,.34f,.34f,.30f),at(w,h,.66f,.34f,.30f),at(w,h,.34f,.66f,.30f),at(w,h,.66f,.66f,.30f))
            1->(0..3).map{at(w,h,.16f+it*.2267f,.50f,.34f)}
            2->(0..3).map{at(w,h,.50f,.17f+it*.22f,.33f)}
            3->listOf(at(w,h,.18f,.30f,.32f),at(w,h,.39f,.70f,.32f),at(w,h,.61f,.70f,.32f),at(w,h,.83f,.70f,.32f))
            4->listOf(at(w,h,.35f,.35f,.29f),at(w,h,.65f,.35f,.29f),at(w,h,.35f,.65f,.29f),at(w,h,.65f,.65f,.29f))
            5->listOf(at(w,h,.27f,.34f,.29f),at(w,h,.73f,.34f,.29f),at(w,h,.27f,.66f,.29f),at(w,h,.73f,.66f,.29f))
            6->listOf(at(w,h,.25f,.50f,.43f),at(w,h,.50f,.50f,.43f),at(w,h,.75f,.50f,.43f))
            7->listOf(at(w,h,.50f,.27f,.30f),at(w,h,.27f,.50f,.30f),at(w,h,.73f,.50f,.30f),at(w,h,.50f,.73f,.30f))
            8->listOf(at(w,h,.25f,.23f,.29f),at(w,h,.25f,.74f,.29f),at(w,h,.50f,.74f,.29f),at(w,h,.75f,.74f,.29f))
            9->listOf(at(w,h,.28f,.50f,.48f),at(w,h,.73f,.31f,.27f),at(w,h,.73f,.69f,.27f))
            // Авторский виджет пользователя: две крупные иконки слева,
            // восемь компактных справа. Одна и та же узнаваемая схема
            // сохраняется и в широком превью каталога, и в добавленном виджете.
            10->if(w>h*1.12f){
                val big=min(h*.68f,w*.20f)
                val small=min(h*.38f,w*.105f)
                listOf(cell(w*.14f,h*.28f,big),cell(w*.14f,h*.72f,big))+
                    listOf(
                        cell(w*.39f,h*.29f,small),cell(w*.55f,h*.29f,small),
                        cell(w*.71f,h*.29f,small),cell(w*.87f,h*.29f,small),
                        cell(w*.39f,h*.71f,small),cell(w*.55f,h*.71f,small),
                        cell(w*.71f,h*.71f,small),cell(w*.87f,h*.71f,small)
                    )
            }else{
                val big=min(h*.36f,w*.21f)
                val small=min(h*.20f,w*.12f)
                val left=w*.17f
                val xs=(0..2).map{w*.39f+(w*.88f-w*.39f)*it/2f}
                val ys=listOf(h*.25f,h*.50f,h*.75f)
                val bx=listOf(w*.52f,w*.76f)
                listOf(cell(left,h*.28f,big),cell(left,h*.72f,big))+
                    listOf(cell(xs[0],ys[0],small),cell(xs[1],ys[0],small),cell(xs[2],ys[0],small),
                        cell(xs[0],ys[1],small),cell(xs[1],ys[1],small),cell(xs[2],ys[1],small),
                        cell(bx[0],ys[2],small),cell(bx[1],ys[2],small))
            }
            11->listOf(at(w,h,.23f,.25f,.28f),at(w,h,.23f,.70f,.28f),at(w,h,.50f,.70f,.28f),at(w,h,.77f,.70f,.28f))
            12->listOf(at(w,h,.37f,.29f,.27f),at(w,h,.68f,.29f,.27f),at(w,h,.20f,.72f,.27f),at(w,h,.50f,.72f,.27f),at(w,h,.80f,.72f,.27f))
            13->listOf(at(w,h,.50f,.50f,.25f),at(w,h,.50f,.20f,.24f),at(w,h,.80f,.50f,.24f),at(w,h,.50f,.80f,.24f),at(w,h,.20f,.50f,.24f))
            14->listOf(at(w,h,.25f,.34f,.29f),at(w,h,.50f,.34f,.29f),at(w,h,.75f,.34f,.29f),at(w,h,.50f,.72f,.29f))
            15->listOf(at(w,h,.50f,.50f,.38f),at(w,h,.22f,.24f,.22f),at(w,h,.78f,.24f,.22f),at(w,h,.22f,.76f,.22f),at(w,h,.78f,.76f,.22f))
            16->listOf(at(w,h,.34f,.23f,.28f),at(w,h,.66f,.23f,.28f),at(w,h,.34f,.50f,.28f),at(w,h,.66f,.50f,.28f),at(w,h,.34f,.77f,.28f),at(w,h,.66f,.77f,.28f))
            17->listOf(at(w,h,.22f,.30f,.25f),at(w,h,.50f,.20f,.25f),at(w,h,.78f,.30f,.25f),at(w,h,.22f,.70f,.25f),at(w,h,.50f,.80f,.25f),at(w,h,.78f,.70f,.25f))
            18->listOf(at(w,h,.50f,.20f,.25f),at(w,h,.79f,.42f,.25f),at(w,h,.68f,.77f,.25f),at(w,h,.32f,.77f,.25f),at(w,h,.21f,.42f,.25f))
            20->grid(.08f,.05f,.92f,.95f,2,4,.86f)
            else->listOf(at(w,h,.18f,.25f,.25f),at(w,h,.42f,.25f,.25f),at(w,h,.66f,.25f,.25f),at(w,h,.34f,.67f,.25f),at(w,h,.58f,.67f,.25f),at(w,h,.82f,.67f,.25f))
        }
    }
    fun draw(q:Q,v:Int){
        val raw=layout(v,q.w,q.h);val scale=if(q.id==0)1f else Store.num(q.ctx,"folder_icon_size_${q.id}",100).coerceIn(60,120)/100f
        val rects=raw.map{r->val rw=r.width()*scale;val rh=r.height()*scale;RectF(r.centerX()-rw/2f,r.centerY()-rh/2f,r.centerX()+rw/2f,r.centerY()+rh/2f)}
        val c=q.c;val fg=q.t.fg;val m=q.m;val pm=q.ctx.packageManager;val apps=if(q.id==0)emptyList()else Store.apps(q.ctx,q.id);val plate=fillP(alphaOf(fg,.09f))
        when(v){
            0,4,7,17->for(r in rects){val e=r.width()*.07f;c.rrect(r.left-e,r.top-e,r.right+e,r.bottom+e,r.width()*.30f,plate)}
            5->c.drawLine(q.w*.50f,q.h*.18f,q.w*.50f,q.h*.82f,strokeP(alphaOf(fg,.18f),m*.012f))
            6->if(rects.isNotEmpty()){val e=m*.06f;c.rrect(rects.first().left-e,rects.first().top-e,rects.last().right+e,rects.last().bottom+e,m*.22f,fillP(alphaOf(fg,.10f)))}
        }
        for((k,r)in rects.withIndex()){val pkg=apps.getOrNull(k);var drawn=false
            if(pkg!=null)try{val d=pm.getApplicationIcon(pkg);d.setBounds(r.left.toInt(),r.top.toInt(),r.right.toInt(),r.bottom.toInt());d.draw(c);drawn=true}catch(_:Exception){}
            if(!drawn){val col=if(q.id==0)SAMPLE[k%SAMPLE.size]else alphaOf(fg,.10f);c.rrect(r.left,r.top,r.right,r.bottom,r.width()*.24f,fillP(col))}
        }
        if(q.id!=0&&apps.isEmpty())c.txt("Выбери приложения",q.cx,q.h-m*.05f,textP(alphaOf(fg,.6f),m*.065f))
    }
}
