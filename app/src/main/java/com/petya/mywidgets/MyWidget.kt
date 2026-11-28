package com.petya.mywidgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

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

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        WidgetUpdater.render(context)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { Store.clearWidget(context, it) }
    }
}
