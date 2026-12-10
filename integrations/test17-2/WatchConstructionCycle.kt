package echo.music.iad1tya.ui.musicdesign

/** Deterministic message rotation; a tap never repeats the previous line consecutively. */
internal object WatchConstructionCycle {
  fun nextIndex(previousIndex: Int, messageCount: Int): Int {
    require(messageCount > 0) { "At least one construction message is required" }
    return Math.floorMod(previousIndex + 1, messageCount)
  }
}
