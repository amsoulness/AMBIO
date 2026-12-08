package echo.music.iad1tya.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.session.MediaSession
import echo.music.iad1tya.R
import echo.music.iad1tya.MainActivity
import echo.music.iad1tya.widget.MusicWidgetReceiver
import timber.log.Timber

/** Publishes directly from the actual player, without waiting for an internal controller. */
class AmbientPlaybackNotification(
  private val service: Service,
  private val notificationId: Int,
  private val bitmapLoader: BitmapLoader,
  private val isLiked: () -> Boolean = { false },
) {
  private val manager = service.getSystemService(NotificationManager::class.java)
  private val handler = Handler(Looper.getMainLooper())
  private var artKey: String? = null
  private var artwork: Bitmap? = null
  private var generation = 0
  private var foreground = false
  private var closed = false

  fun update(session: MediaSession, player: Player) {
    if (closed) return
    if (player.mediaItemCount == 0 || player.playbackState == Player.STATE_IDLE) {
      if (foreground) service.stopForeground(Service.STOP_FOREGROUND_REMOVE)
      foreground = false
      manager.cancel(notificationId)
      return
    }
    manager.createNotificationChannel(NotificationChannel(CHANNEL, "Music playback", NotificationManager.IMPORTANCE_LOW).apply {
      setSound(null, null)
      enableVibration(false)
      lockscreenVisibility = Notification.VISIBILITY_PUBLIC
    })
    val metadata = player.mediaMetadata
    val uri = metadata.artworkUri
    val key = uri?.toString()
    if (key != artKey) {
      artKey = key
      artwork = null
      val requestedGeneration = ++generation
      if (uri != null) {
        val future = bitmapLoader.loadBitmap(uri)
        future.addListener({
          if (!closed && generation == requestedGeneration) {
            artwork = runCatching { future.get() }.getOrNull()
            update(session, player)
          }
        }, { task -> handler.post(task) })
      }
    }
    fun action(label: String, icon: Int, command: String, request: Int): Notification.Action {
      val intent = Intent(service, MusicService::class.java).setAction(command)
      val pending = PendingIntent.getService(service, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
      return Notification.Action.Builder(Icon.createWithResource(service, icon), label, pending).build()
    }
    val active = player.playWhenReady && player.playbackState != Player.STATE_ENDED
    val open = PendingIntent.getActivity(service, 0, Intent(service, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val notification = Notification.Builder(service, CHANNEL)
      .setSmallIcon(R.drawable.ambient_monochrome)
      .setContentTitle(metadata.title ?: player.currentMediaItem?.mediaMetadata?.title ?: "AMBIO")
      .setContentText(metadata.artist ?: metadata.albumArtist)
      .setSubText("AMBIO by ASLNS")
      .setContentIntent(open)
      .setLargeIcon(artwork)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .setCategory(Notification.CATEGORY_TRANSPORT)
      .setShowWhen(false)
      .setOnlyAlertOnce(true)
      .setOngoing(active)
      .setColor(0xFFF2C94C.toInt())
      .addAction(action(if (isLiked()) "Unlike" else "Like", if (isLiked()) R.drawable.ic_heart else R.drawable.ic_heart_outline, MusicWidgetReceiver.ACTION_LIKE, 71))
      .addAction(action("Previous", android.R.drawable.ic_media_previous, MusicWidgetReceiver.ACTION_PREVIOUS, 72))
      .addAction(action(if (player.playWhenReady) "Pause" else "Play", if (player.playWhenReady) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play, MusicWidgetReceiver.ACTION_PLAY_PAUSE, 73))
      .addAction(action("Next", android.R.drawable.ic_media_next, MusicWidgetReceiver.ACTION_NEXT, 74))
      .addAction(action("Repeat", when (player.repeatMode) { Player.REPEAT_MODE_ONE -> R.drawable.repeat_one_on; Player.REPEAT_MODE_ALL -> R.drawable.repeat_on; else -> R.drawable.repeat }, MusicWidgetReceiver.ACTION_REPEAT, 75))
      .setStyle(Notification.MediaStyle().setMediaSession(session.platformToken).setShowActionsInCompactView(1, 2, 3))
      .build()
    try {
      if (active) {
        if (!foreground) service.startForegroundService(Intent(service, MusicService::class.java))
        if (Build.VERSION.SDK_INT >= 29) service.startForeground(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else service.startForeground(notificationId, notification)
        foreground = true
      } else {
        manager.notify(notificationId, notification)
        if (foreground) service.stopForeground(Service.STOP_FOREGROUND_DETACH)
        foreground = false
      }
    } catch (error: IllegalStateException) {
      Timber.e(error, "Ambient media notification foreground transition failed")
      manager.notify(notificationId, notification)
    }
  }

  fun close() {
    closed = true
    generation++
    artwork = null
    if (foreground) service.stopForeground(Service.STOP_FOREGROUND_REMOVE)
    manager.cancel(notificationId)
    foreground = false
  }
  companion object { const val CHANNEL = "ambient_playback_06" }
}
