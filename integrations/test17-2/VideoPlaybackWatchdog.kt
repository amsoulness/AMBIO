package echo.music.iad1tya.ui.screens.podcast

/** Detects a video that claims to play while its media clock has stopped advancing. */
internal class VideoPlaybackWatchdog(private val stallTimeoutMs: Long = 8_000L) {
  private var lastPositionMs = -1L
  private var lastAdvanceAtMs = 0L
  private var recoveryRequested = false

  fun update(isPlaying: Boolean, positionMs: Long, nowMs: Long): Boolean {
    if (!isPlaying) {
      lastPositionMs = positionMs
      lastAdvanceAtMs = nowMs
      return false
    }
    if (lastPositionMs < 0L || positionMs > lastPositionMs) {
      lastPositionMs = positionMs
      lastAdvanceAtMs = nowMs
      return false
    }
    if (!recoveryRequested && nowMs - lastAdvanceAtMs >= stallTimeoutMs) {
      recoveryRequested = true
      return true
    }
    return false
  }
}

/** True when an embedded player can no longer render useful video for the active track. */
internal fun shouldExitEmbeddedPlayer(state: Int, hasStarted: Boolean, uninitializedTicks: Int): Boolean =
  state == 0 || state == -2 || (hasStarted && state == -1 && uninitializedTicks >= 3)
