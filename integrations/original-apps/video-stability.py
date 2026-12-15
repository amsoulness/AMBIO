"""Prevent native Music video playback from leaving a black surface on a stall or early end."""
from pathlib import Path

root = Path(__file__).resolve().parents[2]
app = root / '.ambient-build/echo/app/src/main'
screen = app / 'kotlin/com/music/echo/ui/screens/podcast/PodcastVideoScreen.kt'
watchdog = app / 'kotlin/com/music/echo/ui/screens/podcast/VideoPlaybackWatchdog.kt'
tests = root / '.ambient-build/echo/app/src/test/kotlin/com/music/echo/ui/screens/podcast/VideoPlaybackRecoveryTest.kt'

def replace_once(path: Path, old: str, new: str):
    text = path.read_text(encoding='utf-8')
    if new in text:
        return
    if old not in text:
        raise RuntimeError(f'Video stability integration point missing in {path.name}: {old[:90]!r}')
    path.write_text(text.replace(old, new, 1), encoding='utf-8')

if 'internal fun shouldRecoverFromEarlyNativeVideoEnd' not in watchdog.read_text(encoding='utf-8'):
    replace_once(watchdog,
        '\n/** True when an embedded player can no longer render useful video for the active track. */',
        '''
/** A short video end is treated as a broken stream; genuine completion is left alone. */
internal fun shouldRecoverFromEarlyNativeVideoEnd(positionMs: Long, durationMs: Long): Boolean =
  durationMs > 0L && positionMs < durationMs - 2_000L

/** True when an embedded player can no longer render useful video for the active track. */''')

if 'internal class VideoFrameProgressWatchdog' not in watchdog.read_text(encoding='utf-8'):
    replace_once(watchdog,
        '/** True when an embedded player can no longer render useful video for the active track. */',
        '''/** Detects when audio keeps advancing but the video renderer stops delivering frames. */
internal class VideoFrameProgressWatchdog(private val timeoutMs: Long = 4_500L) {
  @Volatile private var lastFrameAtMs = -1L

  fun onFrame(nowMs: Long) { lastFrameAtMs = nowMs }

  fun isStalled(isPlaying: Boolean, nowMs: Long): Boolean {
    if (!isPlaying) {
      lastFrameAtMs = nowMs
      return false
    }
    val lastFrame = lastFrameAtMs
    if (lastFrame < 0L) {
      lastFrameAtMs = nowMs
      return false
    }
    return nowMs - lastFrame >= timeoutMs
  }
}
/** True when an embedded player can no longer render useful video for the active track. */''')

replace_once(screen,
    '  var isLoadingTracks by remember { mutableStateOf(true) }\n\n  var controlsVisible',
    '''  var isLoadingTracks by remember { mutableStateOf(true) }
  val attemptedNativeSources = remember(videoId, sourceResolutionRevision) { mutableSetOf<String>() }

  fun recoverNativeVideo(message: String) {
    selectedTrack?.videoUrl?.let(attemptedNativeSources::add)
    val next = tracks.firstOrNull { it.videoUrl !in attemptedNativeSources }
    isVideoReady = false
    isBuffering = true
    if (next != null) {
      attemptedNativeSources.add(next.videoUrl)
      selectedTrack = next
      exoPlayer.setMediaSource(buildMediaSource(context, next, okHttpClient))
      exoPlayer.prepare()
      exoPlayer.seekTo(lastKnownPosition.coerceAtLeast(0L))
      exoPlayer.playWhenReady = true
      exoPlayer.play()
    } else {
      selectedTrack = null
      tracks = emptyList()
      embedFailed = true
      exoPlayer.stop()
      playerConnection.player.seekTo(lastKnownPosition.coerceAtLeast(0L))
      playerConnection.player.play()
      isBuffering = false
      videoRecoveryMessage = message
    }
  }

  var controlsVisible''')

replace_once(screen,
    '          isVideoReady = true\n          // Seamless audio handover:',
    '          isVideoReady = true\n          videoRecoveryMessage = null\n          // Seamless audio handover:')

replace_once(screen,
    '          if (playbackState == Player.STATE_READY) {\n            val d = exoPlayer.duration\n            if (d > 0) duration = d\n\n          }\n        }',
    '''          if (playbackState == Player.STATE_READY) {
            val d = exoPlayer.duration
            if (d > 0) duration = d
          } else if (playbackState == Player.STATE_ENDED) {
            val position = exoPlayer.currentPosition.coerceAtLeast(lastKnownPosition)
            if (shouldRecoverFromEarlyNativeVideoEnd(position, exoPlayer.duration)) {
              recoverNativeVideo("Video stream ended early. Reconnecting to another source…")
            } else {
              lastKnownPosition = position
              playerConnection.player.seekTo(position)
              playerConnection.player.play()
              activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
              navController.popBackStack()
            }
          }
        }''')

replace_once(screen,
    '        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {',
    '        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {\n          recoverNativeVideo("Video stream failed. Reconnecting or returning to audio…")\n          return\n          /* legacy handler removed below */')

# Replace the now unreachable original error handler body with a simple listener close.
text = screen.read_text(encoding='utf-8')
marker = '          /* legacy handler removed below */'
if marker in text:
    start = text.index(marker) + len(marker)
    end = text.index('        override fun onIsPlayingChanged(playing: Boolean) {', start)
    text = text[:start] + '\n        }\n\n' + text[end:]
    screen.write_text(text, encoding='utf-8')

screen_text = screen.read_text(encoding='utf-8')
periodic_marker = '  // Periodic position updates\n  LaunchedEffect(exoPlayer, isPlaying) {'
if periodic_marker not in screen_text:
    raise RuntimeError('Video position update integration point is missing')
monitor_marker = '  LaunchedEffect(exoPlayer, selectedTrack, sourceResolutionRevision) {'
monitor_index = screen_text.find(monitor_marker)
periodic_index = screen_text.index(periodic_marker)
canonical_monitor = '''  // Watch decoded-frame delivery and the native playback clock. Audio can advance the
  // merged player timeline even after video frames stop reaching the TextureView.
  LaunchedEffect(exoPlayer, selectedTrack, sourceResolutionRevision) {
    val watchdog = VideoPlaybackWatchdog()
    val frameWatchdog = VideoFrameProgressWatchdog()
    val frameListener = androidx.media3.exoplayer.video.VideoFrameMetadataListener { _, _, _, _ ->
      frameWatchdog.onFrame(android.os.SystemClock.elapsedRealtime())
    }
    exoPlayer.setVideoFrameMetadataListener(frameListener)
    try {
      while (isActive) {
        val active = isVideoReady && exoPlayer.playbackState == Player.STATE_READY && exoPlayer.playWhenReady
        val now = android.os.SystemClock.elapsedRealtime()
        val activelyPlaying = active && exoPlayer.isPlaying
        if (frameWatchdog.isStalled(activelyPlaying, now)) {
          recoverNativeVideo("Video frames stopped while audio continued. Reconnecting to another source…")
          break
        }
        if (watchdog.update(activelyPlaying, exoPlayer.currentPosition, now)) {
          recoverNativeVideo("Video playback clock stopped. Reconnecting to another source…")
          break
        }
        delay(750)
      }
    } finally {
      exoPlayer.clearVideoFrameMetadataListener(frameListener)
    }
  }

'''
if monitor_index >= 0 and monitor_index < periodic_index:
    monitor_start = screen_text.rfind('\n\n', 0, monitor_index) + 2
    screen.write_text(screen_text[:monitor_start] + canonical_monitor + screen_text[periodic_index:], encoding='utf-8')
elif monitor_index < 0:
    screen.write_text(screen_text.replace(periodic_marker, canonical_monitor + periodic_marker, 1), encoding='utf-8')

tests.parent.mkdir(parents=True, exist_ok=True)
tests.write_text('''package echo.music.iad1tya.ui.screens.podcast

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoPlaybackRecoveryTest {
  @Test fun earlyEndRequestsRecovery() {
    assertTrue(shouldRecoverFromEarlyNativeVideoEnd(4_000L, 180_000L))
  }

  @Test fun naturalEndDoesNotRequestRecovery() {
    assertFalse(shouldRecoverFromEarlyNativeVideoEnd(179_000L, 180_000L))
  }

  @Test fun unknownDurationDoesNotCauseRetryLoop() {
    assertFalse(shouldRecoverFromEarlyNativeVideoEnd(4_000L, 0L))
  }

  @Test fun frameWatchdogWaitsForFrameTimeout() {
    val watchdog = VideoFrameProgressWatchdog(4_500L)
    watchdog.onFrame(1_000L)
    assertFalse(watchdog.isStalled(true, 5_499L))
    assertTrue(watchdog.isStalled(true, 5_500L))
  }

  @Test fun frameWatchdogResetsWhenPausedAndWhenFramesResume() {
    val watchdog = VideoFrameProgressWatchdog(4_500L)
    watchdog.onFrame(1_000L)
    assertFalse(watchdog.isStalled(false, 5_000L))
    assertFalse(watchdog.isStalled(true, 5_001L))
    watchdog.onFrame(5_500L)
    assertFalse(watchdog.isStalled(true, 9_000L))
  }
}
''', encoding='utf-8')

print('Native video stall and premature-end recovery integrated with regression tests.')
