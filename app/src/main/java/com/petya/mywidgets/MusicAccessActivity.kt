package com.petya.mywidgets

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast

/**
 * Explains the scope of Android's notification-listener permission before opening system settings.
 */
class MusicAccessActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AlertDialog.Builder(this)
            .setTitle("Доступ к уведомлениям для музыки")
            .setMessage(
                "Android предоставляет службе системный доступ к событиям уведомлений. " +
                    "Это широкое разрешение: технически служба может получать уведомления разных приложений. " +
                    "В My Widgets обработчики не читают текст чужих уведомлений и не отправляют его на сервер. " +
                    "Разрешение используется, чтобы получить активную медиасессию, показать название трека " +
                    "и исполнителя и управлять воспроизведением. Доступ можно отключить в настройках Android."
            )
            .setPositiveButton("Открыть настройки") { _, _ ->
                try {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(
                        this,
                        "Открой настройки Android → Доступ к уведомлениям",
                        Toast.LENGTH_LONG
                    ).show()
                }
                finish()
            }
            .setNegativeButton("Не сейчас") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }
}
