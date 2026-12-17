package com.petya.mywidgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Минутный тик обновляет часы/батарею; погода запрашивается не чаще одного раза в 30 минут. */
class TickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_WALLPAPER_CHANGED ||
            intent.action == "android.intent.action.UI_MODE_CHANGED" ||
            intent.action == Intent.ACTION_CONFIGURATION_CHANGED) {
            WidgetUpdater.render(context)
            return
        }
        WidgetUpdater.renderLibrary(context, true)
        if (!Store.weatherUpdateDue(context) || Store.lat(context) == null || Store.lon(context) == null) return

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
}
