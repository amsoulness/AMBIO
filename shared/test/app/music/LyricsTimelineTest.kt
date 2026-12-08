package app.music

import kotlin.test.Test
import kotlin.test.assertEquals

class LyricsTimelineTest {
    @Test
    fun `the latest line at or before the playhead wins including equal timestamps`() {
        val lines = listOf(LyricLine(1000, "first"), LyricLine(2000, "second"), LyricLine(2000, "translation"))
        assertEquals(-1, lyricIndexAt(lines, 999))
        assertEquals(0, lyricIndexAt(lines, 1000))
        assertEquals(2, lyricIndexAt(lines, 2000))
        assertEquals(2, lyricIndexAt(lines, 5000))
        assertEquals(-1, lyricIndexAt(emptyList(), 0))
    }

    @Test
    fun `LRC handles repeated timestamps fractions and metadata`() {
        val lines = parseLrc("[ar:Artist]\n[00:02.50][00:01.005]Hello\n[00:99]Invalid")
        assertEquals(listOf(LyricLine(1005, "Hello"), LyricLine(2500, "Hello")), lines)
    }
}
