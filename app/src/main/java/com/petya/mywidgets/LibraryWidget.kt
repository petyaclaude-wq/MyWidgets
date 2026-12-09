package com.petya.mywidgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle

class LibraryWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) Store.adoptPending(context, id)
        WidgetUpdater.renderLibrary(context)
        val pending = goAsync()
        Thread {
            try {
                if (WidgetUpdater.fetchWeather(context)) WidgetUpdater.renderLibrary(context)
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }.start()
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val id = intent.getIntExtra("wid", 0)
        when (intent.action) {
            ACTION_TALLY -> {
                Store.setNum(context, "tally_$id", Store.num(context, "tally_$id") + 1)
                WidgetUpdater.renderLibrary(context)
            }
            ACTION_TODO -> {
                val i = intent.getIntExtra("i", 0)
                Store.setNum(context, "done_$id", Store.num(context, "done_$id") xor (1 shl i))
                WidgetUpdater.renderLibrary(context)
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        WidgetUpdater.renderLibrary(context)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { Store.clearWidget(context, it) }
    }

    companion object {
        const val ACTION_TALLY = "com.petya.mywidgets.TALLY"
        const val ACTION_TODO = "com.petya.mywidgets.TODO"
    }
}
