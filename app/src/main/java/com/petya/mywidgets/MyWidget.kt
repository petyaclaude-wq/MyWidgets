package com.petya.mywidgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class MyWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        WidgetUpdater.render(context)
        val pending = goAsync()
        Thread {
            try {
                if (WidgetUpdater.fetchWeather(context)) WidgetUpdater.render(context)
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }.start()
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT) {
            Store.next(context)
            WidgetUpdater.render(context)
        }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { Store.clearWidget(context, it) }
    }

    companion object {
        const val ACTION_NEXT = "com.petya.mywidgets.NEXT"
    }
}
