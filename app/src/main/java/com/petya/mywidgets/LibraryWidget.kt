package com.petya.mywidgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle

class LibraryWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) Store.adoptPending(context, id)
        WidgetUpdater.renderLibrary(context)
        schedule(context)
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

    override fun onEnabled(context: Context) {
        schedule(context)
    }

    override fun onDisabled(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(tickIntent(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TICK) WidgetUpdater.renderLibrary(context, true)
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
        const val ACTION_TICK = "com.petya.mywidgets.TICK"

        private fun tickIntent(ctx: Context): PendingIntent =
            PendingIntent.getBroadcast(
                ctx, 7,
                Intent(ctx, LibraryWidget::class.java).setAction(ACTION_TICK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        /** Раз в минуту перерисовываем виджеты, чтобы часы и батарея были свежими. */
        fun schedule(ctx: Context) {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val now = System.currentTimeMillis()
            am.setRepeating(AlarmManager.RTC, now - now % 60000L + 60000L, 60000L, tickIntent(ctx))
        }
    }
}
