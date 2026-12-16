package echo.music.iad1tya.podcast

import com.music.innertube.models.SongItem
import java.text.Normalizer
import java.util.Locale
import kotlin.math.*

internal data class SourceHit(val song: SongItem, val provider: String, val verifiedChannel: Boolean = false)
internal data class RankedSource(val hit: SourceHit, val confidence: Int, val verified: Boolean)

internal object Originality {
  private val feature = Regex("""(?i)\s*[(\[]\s*(?:feat(?:uring)?|ft)\.?\s+[^)\]]+[)\]]""")
  private val sourceContext = Regex("""(?i)\s*[\[(]\s*(?:from\s+[\"'][^\"']+[\"']|from\s+[^)\]]+|movie\s*:\s*[^)\]]+)[)\]]\s*""")
  private val noise = Regex("""(?i)\b(?:official(?: music)?(?: video| audio)?|music video|topic|vevo|(?:\d{4}\s+)?remaster(?:ed)?|hd|4k)\b""")
  private val editions = Regex("""\b(?:rock version|cover|remix|slowed|reverb|sped up|lo ?fi|8d|nightcore|karaoke|instrumental|ringtone|status|live|unplugged|acoustic|reprise|mashup|lyrics?|lyrical|bootleg|fan edit|female version|male version)\b""")
  fun cleanTitle(s: String): String = s.replace(sourceContext, " ").replace(feature, " ")
    .replace(Regex("\\s+"), " ").trim().ifEmpty { s.trim() }
  fun normalize(s: String): String = Normalizer.normalize(cleanTitle(s), Normalizer.Form.NFD)
    .replace(Regex("""\p{M}+"""), "").lowercase(Locale.ROOT).replace(noise, " ")
    .replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()
  private fun tokens(s: String) = s.split(' ').filter(String::isNotEmpty).toSet()
  private fun editSimilarity(a: String, b: String): Double {
    if (a == b) return 1.0
    if (a.isEmpty() || b.isEmpty()) return 0.0
    val row = IntArray(b.length + 1) { it }
    for (i in a.indices) {
      var diagonal = row[0]
      row[0] = i + 1
      for (j in b.indices) {
        val previous = row[j+1]
        row[j+1] = minOf(previous + 1, row[j] + 1, diagonal + if (a[i] == b[j]) 0 else 1)
        diagonal = previous
      }
    }
    return 1.0 - row.last().toDouble() / max(a.length, b.length)
  }
  private fun jaroWinkler(left:String,right:String):Double {
    if(left == right) return 1.0
    if(left.isEmpty() || right.isEmpty()) return 0.0
    val radius = (max(left.length,right.length)/2 - 1).coerceAtLeast(0)
    val used = BooleanArray(right.length)
    val matched = StringBuilder()
    for(i in left.indices) {
      val hit = ((i-radius).coerceAtLeast(0)..(i+radius).coerceAtMost(right.lastIndex)).firstOrNull {
        !used[it] && left[i] == right[it]
      } ?: continue
      used[hit] = true
      matched.append(left[i])
    }
    val count = matched.length.toDouble()
    if(count == 0.0) return 0.0
    val other = right.filterIndexed { index,_ -> used[index] }
    val transpositions = matched.indices.count { matched[it] != other[it] } / 2.0
    val base = (count/left.length + count/right.length + (count-transpositions)/count)/3
    val prefix = left.commonPrefixWith(right).length.coerceAtMost(4)
    return if(base > 0.7) base + prefix*0.1*(1-base) else base
  }

  fun rank(title: String, artist: String, duration: Int, video: Boolean, hits: List<SourceHit>): List<RankedSource> {
    val wanted = normalize(title)
    val artists = normalize(artist)
    val titleSet = tokens(wanted)
    val artistSet = tokens(artists)
    val unique = hits.distinctBy { it.song.id }
    val docs = unique.map { tokens(normalize(it.song.title)) }
    val df = docs.flatten().groupingBy { it }.eachCount()
    fun weight(token: String) = (1 + ln((1.0 + docs.size) / (1.0 + (df[token] ?: 0)))).pow(2)
    val requested = editions.findAll(wanted).map { it.value }.toSet()
    return unique.mapIndexed { index, hit ->
      val song = hit.song
      val names = normalize(song.artists.joinToString(" ") { it.name })
      val nameSet = tokens(names)
      val ct = normalize(song.title)
      val stripped = docs[index] - (nameSet - titleSet)
      val denom = sqrt(titleSet.sumOf(::weight) * stripped.sumOf(::weight))
      val cosine = if (denom > 0) titleSet.intersect(stripped).sumOf(::weight) / denom else 0.0
      val segmentMatches = song.title.split('|', '–').any { normalize(it) == wanted }
      val titleMatch = if (segmentMatches) 1.0 else max(cosine, (editSimilarity(wanted.take(180),ct.take(180)) + jaroWinkler(wanted.take(180),ct.take(180))) / 2)
      val credited = artistSet.isNotEmpty() && docs[index].containsAll(artistSet)
      val artistMatch = if (video && credited && segmentMatches) 1.0 else if (artistSet.isEmpty() || nameSet.isEmpty()) 0.0 else
        artistSet.intersect(nameSet).size.toDouble() / min(artistSet.size, nameSet.size)
      val mismatch = editions.findAll(ct).map { it.value }.toSet() != requested
      val delta = song.duration?.takeIf { duration > 0 }?.let { abs(it - duration) }
      // The catalog may expose a label channel ID without its verification badge.
      val labelChannel = hit.verifiedChannel || song.artists.any { it.id == "UCM1VesJtJ9vTXcMLLr_FfdQ" }
      val official = (video && labelChannel && credited && segmentMatches) || song.musicVideoType == (if (video) "MUSIC_VIDEO_TYPE_OMV" else "MUSIC_VIDEO_TYPE_ATV") ||
        song.artists.any { it.name.endsWith("VEVO",true) || it.name.endsWith(" - Topic",true) } ||
        (video && song.title.contains("official",true) && artistSet == nameSet)
      val lengthScore = delta?.let { (1.0 - it.toDouble() / (if (video) 90 else 20)).coerceAtLeast(0.0) } ?: 0.35
      val verified = artistSet.isNotEmpty() && titleSet.isNotEmpty() && official && !mismatch && titleMatch >= 0.82 && artistMatch >= 0.8 &&
        (delta == null || delta <= if (video) 75 else 8) && (!video || song.musicVideoType != "MUSIC_VIDEO_TYPE_ATV")
      val score = 100 * (0.49*titleMatch + 0.28*artistMatch + 0.13*lengthScore + if (official) 0.1 else 0.0)
      RankedSource(hit, (score - if (mismatch) 50 else 0).roundToInt().coerceIn(0,100), verified)
    }.sortedWith(compareByDescending<RankedSource> { it.verified }.thenByDescending { it.confidence }.thenBy { it.hit.song.id })
  }
}
