package com.petya.mywidgets

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.widget.Toast

/** Receives media-session notifications. The user explicitly grants notification access in Android settings. */
class MusicNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        MusicSessions.refresh(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        MusicSessions.refresh(this)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        MusicSessions.refresh(this)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        MusicSessions.refresh(this)
    }
}

data class MusicSnapshot(
    val title: String,
    val artist: String,
    val album: String,
    val playing: Boolean,
    val duration: Long,
    val position: Long,
    val artwork: android.graphics.Bitmap?
)

object MusicSessions {
    const val ACTION_PREVIOUS = "com.petya.mywidgets.MUSIC_PREVIOUS"
    const val ACTION_TOGGLE = "com.petya.mywidgets.MUSIC_TOGGLE"
    const val ACTION_NEXT = "com.petya.mywidgets.MUSIC_NEXT"

    fun controller(context: Context): MediaController? {
        return try {
            val mgr = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val listener = ComponentName(context, MusicNotificationListener::class.java)
            val sessions = mgr.getActiveSessions(listener)
            sessions.firstOrNull {
                val state = it.playbackState?.state
                state == android.media.session.PlaybackState.STATE_PLAYING ||
                    state == android.media.session.PlaybackState.STATE_BUFFERING
            } ?: sessions.firstOrNull()
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun snapshot(context: Context): MusicSnapshot {
        val ctl = controller(context)
        val meta = ctl?.metadata
        val state = ctl?.playbackState
        val art = try {
            meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        } catch (_: Exception) { null }
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            ?: if (ctl == null) "Подключи плеер" else "Без названия"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
            ?: if (ctl == null) "Нажми «Подключить» в My Widgets" else "Неизвестный исполнитель"
        return MusicSnapshot(
            title = title,
            artist = artist,
            album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: "",
            playing = state?.state == android.media.session.PlaybackState.STATE_PLAYING,
            duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            position = (state?.position ?: 0L).coerceAtLeast(0L),
            artwork = art
        )
    }

    fun refresh(context: Context) {
        try { WidgetUpdater.renderLibrary(context) } catch (_: Exception) { }
    }

    fun requestAccess(context: Context) {
        try {
            context.startActivity(
                Intent(context, MusicAccessActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            Toast.makeText(context, "Открой My Widgets и нажми «Подключить музыку», чтобы увидеть объяснение разрешения", Toast.LENGTH_LONG).show()
        }
    }
}

class MusicControlReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val controller = MusicSessions.controller(context)
        if (controller == null) {
            MusicSessions.requestAccess(context)
            return
        }
        try {
            when (intent.action) {
                MusicSessions.ACTION_PREVIOUS -> controller.transportControls.skipToPrevious()
                MusicSessions.ACTION_NEXT -> controller.transportControls.skipToNext()
                MusicSessions.ACTION_TOGGLE -> {
                    if (controller.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING) {
                        controller.transportControls.pause()
                    } else controller.transportControls.play()
                }
            }
        } catch (_: Exception) { }
        WidgetUpdater.renderLibrary(context)
    }
}
