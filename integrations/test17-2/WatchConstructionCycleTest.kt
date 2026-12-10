package echo.music.iad1tya.ui.musicdesign

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WatchConstructionCycleTest {
  @Test fun rotatesToANewLineAndWrapsWithoutRepeating() {
    val count = 4
    var last = -1
    repeat(12) {
      val next = WatchConstructionCycle.nextIndex(last, count)
      if (last >= 0) assertNotEquals(last, next)
      assertEquals(Math.floorMod(last + 1, count), next)
      last = next
    }
  }

  @Test fun rejectsAnEmptyMessagePool() {
    try {
      WatchConstructionCycle.nextIndex(-1, 0)
      throw AssertionError("Expected an empty message pool to be rejected")
    } catch (_: IllegalArgumentException) {
      // expected
    }
  }
}
