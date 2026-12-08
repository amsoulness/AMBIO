package app.music

data class LyricLine(val atMillis: Long, val text: String)

/** Kotlin port of Echo Desktop's lyrics.IndexAt (upstream/echo-desktop/internal/lyrics/lyrics.go). */
fun lyricIndexAt(lines: List<LyricLine>, positionMillis: Long): Int {
    var low = 0
    var high = lines.size
    while (low < high) {
        val middle = low + (high - low) / 2
        if (lines[middle].atMillis > positionMillis) high = middle else low = middle + 1
    }
    return low - 1
}

fun parseLrc(text: String): List<LyricLine> {
    val stamp = Regex("\\[(\\d+):(\\d{2})(?:[.:](\\d{1,3}))?]")
    return text.lineSequence().flatMap { row ->
        val words = row.replace(stamp, "").trim()
        stamp.findAll(row).mapNotNull { match ->
            val minutes = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
            val seconds = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
            if (seconds > 59 || minutes > 100_000) return@mapNotNull null
            val fraction = match.groupValues[3].padEnd(3, '0').take(3).toLongOrNull() ?: 0
            LyricLine(minutes * 60_000 + seconds * 1000 + fraction, words)
        }
    }.sortedBy { it.atMillis }.toList()
}
