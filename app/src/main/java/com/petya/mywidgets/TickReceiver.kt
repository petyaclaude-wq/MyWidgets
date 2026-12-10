package com.petya.mywidgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Минутный будильник. Приёмник закрыт для других приложений (exported=false), его не дёрнет посторонний. */
class TickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WidgetUpdater.renderLibrary(context, true)
    }
}
