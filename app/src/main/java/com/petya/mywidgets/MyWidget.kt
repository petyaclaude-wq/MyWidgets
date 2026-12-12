package com.petya.mywidgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

class MyWidget : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        LibraryWidget.schedule(context)
    }

    override fun onDisabled(context: Context) {
        LibraryWidget.cancelIfNoTimedWidgets(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { Store.adoptRestoredWidget(context, it, "photo") }
        LibraryWidget.schedule(context)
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
