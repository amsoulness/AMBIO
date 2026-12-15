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
  private var currentPlayer: Player? = null
  private val controls = android.media.session.MediaSession(service, "AMBIO playback controls").apply {
    setCallback(object : android.media.session.MediaSession.Callback() {
      override fun onPlay() { currentPlayer?.play() }
      override fun onPause() { currentPlayer?.pause() }
      override fun onStop() { currentPlayer?.stop() }
      override fun onSkipToNext() { currentPlayer?.seekToNext() }
      override fun onSkipToPrevious() { currentPlayer?.seekToPrevious() }
      override fun onSeekTo(pos: Long) { currentPlayer?.seekTo(pos.coerceAtLeast(0)) }
      override fun onCustomAction(action: String, extras: android.os.Bundle?) {
        val command = when(action) { "ambio.like" -> MusicWidgetReceiver.ACTION_LIKE; "ambio.repeat" -> MusicWidgetReceiver.ACTION_REPEAT; else -> return }
        service.startService(Intent(service, MusicService::class.java).setAction(command))
      }
    }, handler)
    setPlaybackToLocal(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build())
  }

  fun update(session: MediaSession, player: Player) {
    if (closed) return
    currentPlayer = player
    if (player.mediaItemCount == 0 || player.playbackState == Player.STATE_IDLE) {
      if (foreground) service.stopForeground(Service.STOP_FOREGROUND_REMOVE)
      foreground = false
      manager.cancel(notificationId)
      controls.isActive = false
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
    controls.setSessionActivity(open)
    val frameworkState = when(player.playbackState) {
      Player.STATE_BUFFERING -> android.media.session.PlaybackState.STATE_BUFFERING
      Player.STATE_ENDED -> android.media.session.PlaybackState.STATE_STOPPED
      else -> if(player.playWhenReady) android.media.session.PlaybackState.STATE_PLAYING else android.media.session.PlaybackState.STATE_PAUSED
    }
    val actions = android.media.session.PlaybackState.ACTION_PLAY or android.media.session.PlaybackState.ACTION_PAUSE or
      android.media.session.PlaybackState.ACTION_PLAY_PAUSE or android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS or
      android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT or android.media.session.PlaybackState.ACTION_SEEK_TO or
      android.media.session.PlaybackState.ACTION_STOP
    controls.setPlaybackState(android.media.session.PlaybackState.Builder()
      .setActions(actions)
      .setState(frameworkState, player.currentPosition.coerceAtLeast(0), if(player.playWhenReady) player.playbackParameters.speed else 0f, android.os.SystemClock.elapsedRealtime())
      .addCustomAction(android.media.session.PlaybackState.CustomAction.Builder("ambio.like", if(isLiked()) "Unlike" else "Like", if(isLiked()) R.drawable.ic_heart else R.drawable.ic_heart_outline).build())
      .addCustomAction(android.media.session.PlaybackState.CustomAction.Builder("ambio.repeat", when(player.repeatMode){Player.REPEAT_MODE_ONE -> "Repeat one";Player.REPEAT_MODE_ALL -> "Repeat all";else -> "Repeat off"}, when(player.repeatMode){Player.REPEAT_MODE_ONE -> R.drawable.repeat_one_on;Player.REPEAT_MODE_ALL -> R.drawable.repeat_on;else -> R.drawable.repeat}).build())
      .build())
    controls.setMetadata(android.media.MediaMetadata.Builder()
      .putString(android.media.MediaMetadata.METADATA_KEY_TITLE, metadata.title?.toString() ?: "AMBIO")
      .putString(android.media.MediaMetadata.METADATA_KEY_ARTIST, metadata.artist?.toString().orEmpty())
      .putString(android.media.MediaMetadata.METADATA_KEY_ALBUM, metadata.albumTitle?.toString().orEmpty())
      .putLong(android.media.MediaMetadata.METADATA_KEY_DURATION, player.duration.coerceAtLeast(0))
      .putBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART, artwork)
      .build())
    controls.isActive = true
    val notification = Notification.Builder(service, CHANNEL)
      .setSmallIcon(R.drawable.ambient_monochrome)
      .setContentTitle(metadata.title ?: player.currentMediaItem?.mediaMetadata?.title ?: "AMBIO")
      .setContentText(metadata.artist ?: metadata.albumArtist)
      .setSubText("AMBIO by Aslns")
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
      .setStyle(Notification.MediaStyle().setMediaSession(controls.sessionToken).setShowActionsInCompactView(1, 2, 3))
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
    controls.isActive = false
    controls.release()
    currentPlayer = null
    generation++
    artwork = null
    if (foreground) service.stopForeground(Service.STOP_FOREGROUND_REMOVE)
    manager.cancel(notificationId)
    foreground = false
  }
  companion object { const val CHANNEL = "ambient_playback_06" }
}
