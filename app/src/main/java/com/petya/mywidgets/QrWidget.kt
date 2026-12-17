package com.petya.mywidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.RemoteViews

/** A compact 1×1 home-screen shortcut that opens the in-app QR reader. */
class QrWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        render(context, ids)
    }

    companion object {
        fun ids(context: Context): IntArray = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, QrWidget::class.java))

        /** Rebuilds the QR tile from the current system palette, including existing instances. */
        fun render(context: Context, widgetIds: IntArray = ids(context)) {
            if (widgetIds.isEmpty()) return

            val night = (context.resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            val fallback = if (night) {
                Theme(0xFF171923.toInt(), 0xFFF9FAFB.toInt(), 0xFF9CA3AF.toInt())
            } else {
                Theme(0xFFF8FAFC.toInt(), 0xFF111827.toInt(), 0xFF64748B.toInt())
            }
            val theme = SystemThemeColors.theme(context, fallback)
            val first = mix(theme.bg, theme.accent, if (night) 0.30f else 0.13f)
            val second = mix(theme.bg, theme.accent, if (night) 0.44f else 0.23f)

            val background = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(background)
            GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(first, second)
            ).apply {
                cornerRadius = 30f
                setBounds(0, 0, 128, 128)
                draw(canvas)
            }

            val icon = context.getDrawable(R.drawable.ic_qr_widget)?.mutate()?.apply {
                setTint(theme.accent)
            }?.toFitBitmap(96)

            val manager = AppWidgetManager.getInstance(context)
            for (id in widgetIds) {
                val views = RemoteViews(context.packageName, R.layout.qr_widget)
                views.setImageViewBitmap(R.id.qr_bg, background)
                if (icon != null) views.setImageViewBitmap(R.id.qr_icon, icon)
                val open = Intent(context, QrScanActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val pi = PendingIntent.getActivity(
                    context, 73000 + id, open,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.qr_root, pi)
                manager.updateAppWidget(id, views)
            }
            background.recycle()
            icon?.recycle()
        }

        private fun mix(from: Int, to: Int, amount: Float): Int {
            val a = amount.coerceIn(0f, 1f)
            val b = 1f - a
            return Color.rgb(
                (Color.red(from) * b + Color.red(to) * a).toInt(),
                (Color.green(from) * b + Color.green(to) * a).toInt(),
                (Color.blue(from) * b + Color.blue(to) * a).toInt()
            )
        }
    }
}
