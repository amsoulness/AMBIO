package echo.music.iad1tya.ui.screens.podcast

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoPlaybackWatchdogTest {
  @Test fun advancingVideoNeverRecovers() {
    val watchdog = VideoPlaybackWatchdog()
    assertFalse(watchdog.update(true, 0, 0))
    assertFalse(watchdog.update(true, 4_000, 4_000))
    assertFalse(watchdog.update(true, 12_000, 12_000))
  }

  @Test fun playingClockStallRequestsExactlyOneRecovery() {
    val watchdog = VideoPlaybackWatchdog()
    assertFalse(watchdog.update(true, 1_000, 100))
    assertFalse(watchdog.update(true, 1_000, 8_099))
    assertTrue(watchdog.update(true, 1_000, 8_100))
    assertFalse(watchdog.update(true, 1_000, 20_000))
  }

  @Test fun pauseDoesNotTriggerRecoveryAndNextPlayGetsFreshWindow() {
    val watchdog = VideoPlaybackWatchdog()
    assertFalse(watchdog.update(true, 1_000, 0))
    assertFalse(watchdog.update(false, 1_000, 20_000))
    assertFalse(watchdog.update(true, 1_000, 20_001))
    assertTrue(watchdog.update(true, 1_000, 28_001))
  }

  @Test fun endedOrFailedEmbedExitsInsteadOfLeavingBlackSurface() {
    assertTrue(shouldExitEmbeddedPlayer(0, true, 0))
    assertTrue(shouldExitEmbeddedPlayer(-2, false, 0))
    assertFalse(shouldExitEmbeddedPlayer(-1, true, 2))
    assertTrue(shouldExitEmbeddedPlayer(-1, true, 3))
    assertFalse(shouldExitEmbeddedPlayer(-1, false, 9))
  }
}
