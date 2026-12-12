package com.petya.mywidgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle

open class LibraryWidget : AppWidgetProvider() {
    protected open val restoreGroup: String = "library_square"

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) {
            Store.adoptRestoredWidget(context, id, restoreGroup)
            Store.adoptPending(context, id)
        }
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
        cancelIfNoTimedWidgets(context)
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
        private fun tickIntent(ctx: Context): PendingIntent =
            PendingIntent.getBroadcast(
                ctx, 7,
                Intent(ctx, TickReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        /** Раз в минуту перерисовываем виджеты, чтобы часы и батарея были свежими. */
        fun schedule(ctx: Context) {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val now = System.currentTimeMillis()
            am.setRepeating(AlarmManager.RTC, now - now % 60000L + 60000L, 60000L, tickIntent(ctx))
        }

        fun allIds(ctx: Context): IntArray {
            val manager = AppWidgetManager.getInstance(ctx)
            val ids = mutableListOf<Int>()
            ids.addAll(manager.getAppWidgetIds(android.content.ComponentName(ctx, LibraryWidget::class.java)).toList())
            ids.addAll(manager.getAppWidgetIds(android.content.ComponentName(ctx, LibraryWidgetWide::class.java)).toList())
            ids.addAll(manager.getAppWidgetIds(android.content.ComponentName(ctx, LibraryWidgetLarge::class.java)).toList())
            ids.addAll(manager.getAppWidgetIds(android.content.ComponentName(ctx, LibraryWidgetTall::class.java)).toList())
            ids.addAll(manager.getAppWidgetIds(android.content.ComponentName(ctx, LibraryWidgetFolder24::class.java)).toList())
            return ids.toIntArray()
        }

        fun cancelIfNoTimedWidgets(ctx: Context) {
            val manager = AppWidgetManager.getInstance(ctx)
            val hasLibrary = allIds(ctx).isNotEmpty()
            val hasPhoto = manager.getAppWidgetIds(android.content.ComponentName(ctx, MyWidget::class.java)).isNotEmpty()
            if (!hasLibrary && !hasPhoto) {
                val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                am.cancel(tickIntent(ctx))
            }
        }
    }
}

/** Provider variants expose different initial launcher grid sizes. */
class LibraryWidgetWide : LibraryWidget() { override val restoreGroup = "library_wide" }
class LibraryWidgetLarge : LibraryWidget() { override val restoreGroup = "library_large" }
class LibraryWidgetTall : LibraryWidget() { override val restoreGroup = "library_tall" }
class LibraryWidgetFolder24 : LibraryWidget() { override val restoreGroup = "library_folder24" }
